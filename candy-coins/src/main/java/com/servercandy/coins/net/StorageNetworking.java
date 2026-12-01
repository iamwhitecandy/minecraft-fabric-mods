package com.servercandy.coins.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.servercandy.coins.CandyCoinsMod;
import com.servercandy.coins.storage.config.CandyStorageConfig;
import com.servercandy.coins.storage.config.CandyStorageConfigLoader;
import com.servercandy.coins.storage.valet.DayzCarHelper;
import com.servercandy.coins.storage.valet.ParkedVehicleRecord;
import com.servercandy.coins.storage.valet.PlayerGarageData;
import com.servercandy.coins.storage.valet.ValetStorageManager;
import com.servercandy.coins.storage.vault.CandyVaultScreenHandler;
import com.servercandy.coins.storage.vault.PlayerVaultData;
import com.servercandy.coins.storage.vault.VaultInventory;
import com.servercandy.coins.storage.vault.VaultStorageManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class StorageNetworking {
    public record StoragePos(double x, double y, double z) {}

    private static final Map<UUID, StoragePos> ACTIVE_VAULT_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, StoragePos> ACTIVE_VALET_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> ADMIN_TARGET_MAP = new ConcurrentHashMap<>();

    public static void initCommon() {
        PayloadTypeRegistry.playS2C().register(VaultScreenPayload.ID, VaultScreenPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(VaultActionPayload.ID, VaultActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(VaultSyncPayload.ID, VaultSyncPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(OpenValetPayload.ID, OpenValetPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ValetActionPayload.ID, ValetActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ValetSyncPayload.ID, ValetSyncPayload.CODEC);
    }

    public static void initServer() {
        ServerPlayNetworking.registerGlobalReceiver(VaultActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> handleVaultAction(player, payload));
        });

        ServerPlayNetworking.registerGlobalReceiver(ValetActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> handleValetAction(player, payload));
        });
    }

public static void openVault(ServerPlayerEntity player, ServerPlayerEntity targetPlayer, boolean isAdmin) {
        UUID targetUuid = targetPlayer.getUuid();
        String targetName = targetPlayer.getName().getString();
        PlayerVaultData vaultData = VaultStorageManager.getOrCreateVault(targetUuid, player.getRegistryManager());
        VaultInventory vaultInv = new VaultInventory(vaultData);

        ACTIVE_VAULT_POS.put(player.getUuid(), new StoragePos(player.getX(), player.getY(), player.getZ()));
        if (isAdmin) {
            ADMIN_TARGET_MAP.put(player.getUuid(), targetUuid);
        } else {
            ADMIN_TARGET_MAP.remove(player.getUuid());
        }

        JsonObject sync = new JsonObject();
        JsonArray expiries = new JsonArray();
        for (long l : vaultData.getRowExpiries()) {
            expiries.add(l);
        }
        sync.add("expiries", expiries);

        VaultScreenPayload screenData = new VaultScreenPayload(
                player.getX(), player.getY(), player.getZ(),
                isAdmin, targetName, sync.toString()
        );

        player.openHandledScreen(new ExtendedScreenHandlerFactory<VaultScreenPayload>() {
            @Override
            public VaultScreenPayload getScreenOpeningData(ServerPlayerEntity player) {
                return screenData;
            }

            @Override
            public Text getDisplayName() {
                return Text.literal(isAdmin ? ("Склад: " + targetName) : "Личное Хранилище");
            }

            @Override
            public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity p) {
                return new CandyVaultScreenHandler(
                        syncId, inv, vaultInv, vaultData, isAdmin,
                        player.getX(), player.getY(), player.getZ(), targetName
                );
            }
        });
    }

    public static void handleVaultAction(ServerPlayerEntity player, VaultActionPayload payload) {
        StoragePos pos = ACTIVE_VAULT_POS.get(player.getUuid());
        if (pos != null) {
            double maxDist = CandyStorageConfigLoader.get().vault.maxInteractionDistance;
            double dx = player.getX() - pos.x();
            double dy = player.getY() - pos.y();
            double dz = player.getZ() - pos.z();
            if (dx * dx + dy * dy + dz * dz > maxDist * maxDist) {
                player.sendMessage(Text.literal("§cВы отошли слишком далеко от кладовщика!"), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }
        }

        if (payload.action() == VaultActionPayload.ACTION_RENT_ROW) {
            int row = payload.rowIndex();
            if (row < 1 || row >= PlayerVaultData.TOTAL_ROWS) return;

            UUID targetUuid = ADMIN_TARGET_MAP.getOrDefault(player.getUuid(), player.getUuid());
            PlayerVaultData vaultData = VaultStorageManager.getOrCreateVault(targetUuid, player.getRegistryManager());
            CandyStorageConfig.RowRentalConfig cfg = CandyStorageConfigLoader.get().vault.getRowConfig(row);
            if (cfg == null) return;

            Item coinItem = cfg.getCoinItem();
            int cost = cfg.price;
            int hasCoins = countItem(player, coinItem);

            if (hasCoins < cost) {
                String coinName = CandyStorageConfig.getCoinRussianName(cfg.coin);
                player.sendMessage(Text.literal("§cНедостаточно монет! Нужно " + cost + " " + coinName + "."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            removeItem(player, coinItem, cost);
            vaultData.extendRow(row, cfg.durationDays);
            VaultStorageManager.saveVault(vaultData, player.getRegistryManager());

            player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.2f);
            player.sendMessage(Text.literal("§aАренда ряда №" + (row + 1) + " продлена на " + cfg.durationDays + " дн.!"), true);

            JsonObject sync = new JsonObject();
            JsonArray expiries = new JsonArray();
            for (long l : vaultData.getRowExpiries()) {
                expiries.add(l);
            }
            sync.add("expiries", expiries);
            ServerPlayNetworking.send(player, new VaultSyncPayload(sync.toString()));
        }
    }

public static void openValet(ServerPlayerEntity player, ServerPlayerEntity targetPlayer, boolean isAdmin) {
        UUID targetUuid = targetPlayer.getUuid();
        String targetName = targetPlayer.getName().getString();
        PlayerGarageData garageData = ValetStorageManager.getOrCreateGarage(targetUuid);

        ACTIVE_VALET_POS.put(player.getUuid(), new StoragePos(player.getX(), player.getY(), player.getZ()));
        if (isAdmin) {
            ADMIN_TARGET_MAP.put(player.getUuid(), targetUuid);
        } else {
            ADMIN_TARGET_MAP.remove(player.getUuid());
        }

        String json = buildGarageJson(player, targetUuid, garageData);
        ServerPlayNetworking.send(player, new OpenValetPayload(
                player.getX(), player.getY(), player.getZ(),
                isAdmin, targetName, json
        ));
    }

    public static void handleValetAction(ServerPlayerEntity player, ValetActionPayload payload) {
        StoragePos pos = ACTIVE_VALET_POS.get(player.getUuid());
        if (pos != null) {
            double maxDist = CandyStorageConfigLoader.get().valet.maxInteractionDistance;
            double dx = player.getX() - pos.x();
            double dy = player.getY() - pos.y();
            double dz = player.getZ() - pos.z();
            if (dx * dx + dy * dy + dz * dz > maxDist * maxDist) {
                player.sendMessage(Text.literal("§cВы отошли слишком далеко от парковщика!"), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }
        }

        UUID targetUuid = ADMIN_TARGET_MAP.getOrDefault(player.getUuid(), player.getUuid());
        PlayerGarageData garageData = ValetStorageManager.getOrCreateGarage(targetUuid);
        int slotIndex = payload.slotIndex();
        if (slotIndex < 0 || slotIndex >= PlayerGarageData.TOTAL_SLOTS) return;

        ParkedVehicleRecord record = garageData.getSlot(slotIndex);
        if (record == null) return;

        switch (payload.action()) {
            case ValetActionPayload.ACTION_RENT_SLOT -> {
                if (slotIndex == 0) return; // Free slot
                CandyStorageConfig.SlotRentalConfig cfg = CandyStorageConfigLoader.get().valet.getSlotConfig(slotIndex);
                if (cfg == null) return;

                Item coinItem = cfg.getCoinItem();
                int cost = cfg.price;
                int hasCoins = countItem(player, coinItem);

                if (hasCoins < cost) {
                    String coinName = CandyStorageConfig.getCoinRussianName(cfg.coin);
                    player.sendMessage(Text.literal("§cНедостаточно монет! Нужно " + cost + " " + coinName + "."), true);
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                    return;
                }

                removeItem(player, coinItem, cost);
                garageData.extendSlot(slotIndex, cfg.durationDays);
                ValetStorageManager.saveGarage(garageData);

                player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.2f);
                player.sendMessage(Text.literal("§aАренда парковочного места №" + (slotIndex + 1) + " продлена на " + cfg.durationDays + " дн.!"), true);

                syncGarage(player, targetUuid, garageData);
            }

            case ValetActionPayload.ACTION_PARK -> {
                // Freeze mode check: cannot park into a locked/expired slot!
                if (!record.isUnlocked() && !ADMIN_TARGET_MAP.containsKey(player.getUuid())) {
                    player.sendMessage(Text.literal("§cЭтот слот заблокирован! Продлите аренду для парковки."), true);
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                    return;
                }

                if (record.hasVehicle()) {
                    player.sendMessage(Text.literal("§cВ этом слоте уже припаркован автомобиль!"), true);
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                    return;
                }

                ServerWorld world = player.getServerWorld();
                double searchDist = CandyStorageConfigLoader.get().valet.maxCarSearchDistance;
                Box searchBox = Box.of(player.getPos(), searchDist * 2, searchDist * 2, searchDist * 2);
                List<Entity> nearbyEntities = world.getOtherEntities(player, searchBox, DayzCarHelper::isCarEntity);

                if (nearbyEntities.isEmpty()) {
                    player.sendMessage(Text.literal("§cПоблизости не найдено автомобилей! Поставьте машину ближе к парковщику."), true);
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                    return;
                }

                Entity candidateCar = null;
                boolean foundOwnedWithFullTrunk = false;
                boolean foundNotOwned = false;

                for (Entity e : nearbyEntities) {
                    String owner = DayzCarHelper.getOwnerUuid(e);
                    if (owner.equalsIgnoreCase(targetUuid.toString())) {
                        if (!DayzCarHelper.isTrunkEmpty(e)) {
                            foundOwnedWithFullTrunk = true;
                        } else {
                            candidateCar = e;
                            break;
                        }
                    } else {
                        foundNotOwned = true;
                    }
                }

                if (candidateCar == null) {
                    if (foundOwnedWithFullTrunk) {
                        player.sendMessage(Text.literal("§cБагажник автомобиля должен быть абсолютно пуст перед парковкой!"), true);
                    } else if (foundNotOwned) {
                        player.sendMessage(Text.literal("§cВы не являетесь владельцем стоящих рядом автомобилей!"), true);
                    } else {
                        player.sendMessage(Text.literal("§cПодходящих автомобилей для парковки не найдено."), true);
                    }
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                    return;
                }

                DayzCarHelper.ejectPassengers(candidateCar);

                record.setHasVehicle(true);
                record.setVehicleName(DayzCarHelper.getCarTypeName(candidateCar));
                record.setCarType(candidateCar.getType().toString());
                record.setHealth(DayzCarHelper.getHealth(candidateCar));
                record.setFuel(DayzCarHelper.getFuel(candidateCar));
                record.setLocked(DayzCarHelper.isLocked(candidateCar));
                record.setEntityNbt(DayzCarHelper.serializeCar(candidateCar));
                record.setParkedPos(candidateCar.getX(), candidateCar.getY(), candidateCar.getZ(), candidateCar.getYaw());

                candidateCar.discard();
                ValetStorageManager.saveGarage(garageData);

                player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.8f, 1.0f);
                player.sendMessage(Text.literal("§aАвтомобиль «" + record.getVehicleName() + "» успешно запаркован!"), true);
                syncGarage(player, targetUuid, garageData);
            }

            case ValetActionPayload.ACTION_UNPARK -> {
                if (!record.hasVehicle()) {
                    player.sendMessage(Text.literal("§cВ этом слоте нет припаркованного автомобиля!"), true);
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                    return;
                }

                // In Freeze mode, retrieving a parked car is ALWAYS permitted even if the lease is expired!
                ServerWorld world = player.getServerWorld();
                double spawnX;
                double spawnY;
                double spawnZ;
                float spawnYaw;

                if (record.hasParkedPos()) {
                    spawnX = record.getParkedX();
                    spawnY = record.getParkedY() + 0.05;
                    spawnZ = record.getParkedZ();
                    spawnYaw = record.getParkedYaw();
                } else {
                    Vec3d look = player.getRotationVector();
                    spawnX = player.getX() + look.x * 2.5;
                    spawnY = player.getY() + 0.2;
                    spawnZ = player.getZ() + look.z * 2.5;
                    spawnYaw = player.getYaw();
                }

                Entity spawnedCar = DayzCarHelper.spawnCar(world, record.getEntityNbt(), spawnX, spawnY, spawnZ, spawnYaw);
                if (spawnedCar == null) {
                    player.sendMessage(Text.literal("§cОшибка при создании автомобиля в мире!"), true);
                    return;
                }

                String carName = record.getVehicleName();
                record.clearVehicle();
                ValetStorageManager.saveGarage(garageData);

                player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.0f);
                player.sendMessage(Text.literal("§aАвтомобиль «" + carName + "» возвращён на место парковки!"), true);
                syncGarage(player, targetUuid, garageData);
            }
        }
    }

    private static String buildGarageJson(ServerPlayerEntity player, UUID targetUuid, PlayerGarageData garageData) {
        JsonObject root = new JsonObject();

        double searchDist = CandyStorageConfigLoader.get().valet.maxCarSearchDistance;
        Box box = Box.of(player.getPos(), searchDist * 2, searchDist * 2, searchDist * 2);
        List<Entity> cars = player.getServerWorld().getOtherEntities(player, box, e ->
                DayzCarHelper.isCarEntity(e) && DayzCarHelper.getOwnerUuid(e).equalsIgnoreCase(targetUuid.toString())
        );
        root.addProperty("nearbyCars", cars.size());

        JsonArray slotsArr = new JsonArray();
        for (int i = 0; i < PlayerGarageData.TOTAL_SLOTS; i++) {
            ParkedVehicleRecord rec = garageData.getSlot(i);
            JsonObject s = new JsonObject();
            s.addProperty("slotIndex", i);
            s.addProperty("unlocked", rec.isUnlocked());
            s.addProperty("expiry", rec.getExpiryTimestamp());
            s.addProperty("hasVehicle", rec.hasVehicle());
            if (rec.hasVehicle()) {
                s.addProperty("vehicleName", rec.getVehicleName());
                s.addProperty("carType", rec.getCarType());
                s.addProperty("health", rec.getHealth());
                s.addProperty("fuel", rec.getFuel());
                s.addProperty("locked", rec.isLocked());
            }
            slotsArr.add(s);
        }
        root.add("slots", slotsArr);
        return root.toString();
    }

    private static void syncGarage(ServerPlayerEntity player, UUID targetUuid, PlayerGarageData garageData) {
        String json = buildGarageJson(player, targetUuid, garageData);
        ServerPlayNetworking.send(player, new ValetSyncPayload(json));
    }

    private static int countItem(ServerPlayerEntity player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() == item) {
                count += s.getCount();
            }
        }
        return count;
    }

    private static void removeItem(ServerPlayerEntity player, Item item, int amount) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() == item) {
                int take = Math.min(s.getCount(), amount);
                s.decrement(take);
                amount -= take;
                if (amount <= 0) break;
            }
        }
        player.playerScreenHandler.sendContentUpdates();
    }
}
