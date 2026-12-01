package com.servercandy.coins.net;

import com.servercandy.coins.shop.ShopItem;
import com.servercandy.coins.shop.ShopRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import com.servercandy.coins.shop.ShopProfile;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ShopNetworking {
    public record PlayerShopPos(double x, double y, double z) {}

    private static final Map<UUID, ShopProfile> ACTIVE_PROFILES = new ConcurrentHashMap<>();
    private static final Map<UUID, PlayerShopPos> ACTIVE_POSITIONS = new ConcurrentHashMap<>();

    public static void initCommon() {
        PayloadTypeRegistry.playS2C().register(OpenShopPayload.ID, OpenShopPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ShopActionPayload.ID, ShopActionPayload.CODEC);
    }

    public static void initServer() {
        ServerPlayNetworking.registerGlobalReceiver(ShopActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> handleTransaction(player, payload));
        });
    }

    public static void openShopFor(ServerPlayerEntity player, ShopProfile profile, String customTitle) {
        if (profile == null) profile = ShopProfile.ALL;
        String title = (customTitle != null && !customTitle.isEmpty()) ? customTitle : profile.getDefaultTitle();
        ACTIVE_PROFILES.put(player.getUuid(), profile);
        ACTIVE_POSITIONS.put(player.getUuid(), new PlayerShopPos(player.getX(), player.getY(), player.getZ()));

        String json = com.servercandy.coins.shop.ShopConfigLoader.getRawJson();
        ServerPlayNetworking.send(player, new OpenShopPayload(profile.name(), title, json != null ? json : ""));
    }

    public static void openShopFor(ServerPlayerEntity player, String category, String title) {
        ShopProfile profile = ShopProfile.fromString(category);
        openShopFor(player, profile, title);
    }

    public static void handleTransaction(ServerPlayerEntity player, ShopActionPayload payload) {
        ShopItem item = ShopRegistry.getById(payload.entryId());
        if (item == null) return;

        // Anti-exploit: verify distance from shop opening location (max 6 blocks)
        PlayerShopPos openPos = ACTIVE_POSITIONS.get(player.getUuid());
        if (openPos != null) {
            double dx = player.getX() - openPos.x();
            double dy = player.getY() - openPos.y();
            double dz = player.getZ() - openPos.z();
            if (dx * dx + dy * dy + dz * dz > 36.0) {
                player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Вы отошли слишком далеко."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }
        }

        ShopProfile profile = ACTIVE_PROFILES.getOrDefault(player.getUuid(), ShopProfile.ALL);
        if (!profile.allowsCategory(item.getCategory())) {
            player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Товар отсутствует у этого торговца."), true);
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
            return;
        }

        boolean isAll = (payload.quantity() >= 999 || payload.quantity() <= 0);

        if (item.isExchange()) {
            Item inCoin = ShopItem.getCoinItem(item.getExchangeInCoin());
            Item outCoin = ShopItem.getCoinItem(item.getExchangeOutCoin());
            int has = countItem(player, inCoin);
            int unitIn = item.getExchangeInCount();
            int maxTrades = has / unitIn;

            if (maxTrades <= 0) {
                player.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Недостаточно монет для размена (мин. " + unitIn + " шт.)."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            int desiredTrades = isAll ? maxTrades : Math.min(payload.quantity(), maxTrades);
            ItemStack outTemplate = new ItemStack(outCoin);
            int unitOut = item.getExchangeOutCount();

            int trades = calculateFittableTrades(player, inCoin, unitIn, outTemplate, unitOut, desiredTrades);

            if (trades <= 0) {
                player.sendMessage(Text.literal("§8[§4ОБМЕН§8] §7Инвентарь заполнен."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            int needed = unitIn * trades;
            int give = unitOut * trades;

            removeItem(player, inCoin, needed);
            giveItems(player, outTemplate, give);
            player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.7f, 1.3f);

            if (trades < desiredTrades) {
                player.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Обменяно: §f" + needed + " §7➔ §f" + give + " §8(рюкзак полон)."), true);
            } else {
                player.sendMessage(Text.literal("§8[§2ОБМЕН§8] §7Обменяно: §f" + needed + " §7➔ §f" + give + " шт."), true);
            }
            return;
        }

        if (payload.isBuy()) {
            Item coin = ShopItem.getCoinItem(item.getBuyCoin());
            int hasCoins = countItem(player, coin);
            int unitCost = item.getBuyCost();
            int maxAfford = hasCoins / unitCost;

            if (maxAfford <= 0) {
                player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Недостаточно монет для покупки."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            ItemStack toGive = item.createStack();
            if (toGive.isEmpty()) {
                player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Товар недоступен."), true);
                return;
            }

            int maxStack = toGive.getMaxCount();
            int unitCount = Math.max(1, item.getCount());
            int maxTradesForStack = Math.max(1, maxStack / unitCount);
            int desiredTrades = isAll ? Math.min(maxAfford, maxTradesForStack) : 1;

            int trades = calculateFittableTrades(player, coin, unitCost, toGive, unitCount, desiredTrades);

            if (trades <= 0) {
                player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Инвентарь заполнен."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            int totalCost = unitCost * trades;
            int totalItems = unitCount * trades;

            removeItem(player, coin, totalCost);
            giveItems(player, toGive, totalItems);

            player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.7f, 1.2f);
            if (trades < desiredTrades) {
                player.sendMessage(Text.literal("§8[§2ТОРГОВЕЦ§8] §7Куплено: §f" + toGive.getName().getString() + " §7(x" + totalItems + ") §8(рюкзак полон)."), true);
            } else {
                player.sendMessage(Text.literal("§8[§2ТОРГОВЕЦ§8] §7Куплено: §f" + toGive.getName().getString() + " §7(x" + totalItems + ")."), true);
            }
        } else {
            if (item.getSellEarn() <= 0) return;
            Identifier id = Identifier.tryParse(item.getItemId());
            if (id == null || !Registries.ITEM.containsId(id)) return;
            Item goodsItem = Registries.ITEM.get(id);

            int hasGoods = countItem(player, goodsItem);
            int unitGoods = Math.max(1, item.getCount());
            int maxTrades = hasGoods / unitGoods;

            if (maxTrades <= 0) {
                player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Недостаточно предметов для сдачи (мин. " + unitGoods + " шт.)."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            int desiredTrades = isAll ? maxTrades : 1;
            Item coin = ShopItem.getCoinItem(item.getSellCoin());
            int unitEarn = item.getSellEarn();
            ItemStack coinStack = new ItemStack(coin);

            int trades = calculateFittableTrades(player, goodsItem, unitGoods, coinStack, unitEarn, desiredTrades);

            if (trades <= 0) {
                player.sendMessage(Text.literal("§8[§4ТОРГОВЕЦ§8] §7Инвентарь полон. Некуда положить монеты."), true);
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 1.0f, 0.8f);
                return;
            }

            int needed = unitGoods * trades;
            int earnCoins = unitEarn * trades;

            removeItem(player, goodsItem, needed);
            giveItems(player, coinStack, earnCoins);

            player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.7f, 1.0f);
            if (trades < desiredTrades) {
                player.sendMessage(Text.literal("§8[§2ТОРГОВЕЦ§8] §7Сдано: §f" + goodsItem.getName().getString() + " §7x" + needed + " §7(+§f" + earnCoins + " 🍬§7) §8(рюкзак полон)."), true);
            } else {
                player.sendMessage(Text.literal("§8[§2ТОРГОВЕЦ§8] §7Сдано: §f" + goodsItem.getName().getString() + " §7x" + needed + " §7(+§f" + earnCoins + " 🍬§7)."), true);
            }
        }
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

    private static void giveItems(ServerPlayerEntity player, ItemStack template, int amount) {
        int remaining = amount;
        int maxStack = template.getMaxCount();
        while (remaining > 0) {
            int giveNow = Math.min(remaining, maxStack);
            ItemStack stack = template.copy();
            stack.setCount(giveNow);
            if (!player.getInventory().insertStack(stack)) {
                player.getInventory().offerOrDrop(stack);
            }
            remaining -= giveNow;
        }
        player.playerScreenHandler.sendContentUpdates();
    }

    private static Method BACKPACK_GET_SLOT_INV = null;
    private static Method BACKPACK_IS_LOCKED = null;
    private static boolean BACKPACK_INIT_DONE = false;

    private static void initBackpackReflection(ServerPlayerEntity player) {
        if (BACKPACK_INIT_DONE) return;
        BACKPACK_INIT_DONE = true;
        try {
            for (Method m : player.getClass().getMethods()) {
                if (m.getName().equals("backpack_getSlotInventory") && m.getParameterCount() == 0) {
                    BACKPACK_GET_SLOT_INV = m;
                    break;
                }
            }
            Class<?> tierClass = Class.forName("com.example.backpack.item.BackpackTier");
            for (Method m : tierClass.getMethods()) {
                if (m.getName().equals("isInventorySlotLocked") && m.getParameterCount() == 2) {
                    BACKPACK_IS_LOCKED = m;
                    break;
                }
            }
        } catch (Throwable ignored) {}
    }

    public static boolean isSlotLocked(ServerPlayerEntity player, int slot) {
        if (slot < 9 || slot > 35) {
            return false; // Hotbar 0..8 is never locked
        }

        initBackpackReflection(player);

        ItemStack backpackStack = ItemStack.EMPTY;
        if (BACKPACK_GET_SLOT_INV != null) {
            try {
                Object inv = BACKPACK_GET_SLOT_INV.invoke(player);
                if (inv instanceof net.minecraft.inventory.Inventory inventory) {
                    backpackStack = inventory.getStack(0);
                }
            } catch (Throwable ignored) {}
        }

        if (BACKPACK_IS_LOCKED != null) {
            try {
                return (boolean) BACKPACK_IS_LOCKED.invoke(null, slot, backpackStack);
            } catch (Throwable ignored) {}
        }

        if (backpackStack.isEmpty()) {
            return true; // No backpack equipped -> rows 9..35 are locked!
        }
        Identifier bpId = Registries.ITEM.getId(backpackStack.getItem());
        if (bpId != null && bpId.getNamespace().equals("backpack")) {
            String path = bpId.getPath();
            int unlockedRows = 0;
            if (path.contains("large")) unlockedRows = 3;
            else if (path.contains("medium")) unlockedRows = 2;
            else if (path.contains("small")) unlockedRows = 1;

            int row = (slot - 9) / 9;
            return row >= unlockedRows;
        }

        return false;
    }

    /**
     * Simulates trades against the player's unlocked inventory slots to find the maximum
     * number of trades that can be completed without overflowing and dropping items.
     * Accurately accounts for locked inventory rows from the Backpack mod!
     */
    private static int calculateFittableTrades(ServerPlayerEntity player, Item inItem, int unitIn, ItemStack outTemplate, int unitOut, int maxDesiredTrades) {
        if (maxDesiredTrades <= 0) return 0;

        ItemStack[] sim = new ItemStack[36];
        boolean[] locked = new boolean[36];
        for (int i = 0; i < 36; i++) {
            sim[i] = player.getInventory().getStack(i).copy();
            locked[i] = isSlotLocked(player, i);
        }

        int fitTrades = 0;
        int maxStack = outTemplate.getMaxCount();

        for (int t = 0; t < maxDesiredTrades; t++) {
            if (inItem != null && unitIn > 0) {
                if (!takeFromSim(sim, inItem, unitIn)) {
                    break;
                }
            }

            // Try to insert output items in simulation (only into unlocked slots!)
            if (!insertToSim(sim, locked, outTemplate, unitOut, maxStack)) {
                break;
            }

            fitTrades++;
        }

        return fitTrades;
    }

    private static boolean takeFromSim(ItemStack[] sim, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < 36; i++) {
            if (!sim[i].isEmpty() && sim[i].getItem() == item) {
                int take = Math.min(sim[i].getCount(), remaining);
                sim[i].decrement(take);
                remaining -= take;
                if (remaining <= 0) return true;
            }
        }
        return false;
    }

    private static boolean insertToSim(ItemStack[] sim, boolean[] locked, ItemStack template, int amount, int maxStack) {
        int remaining = amount;
        for (int i = 0; i < 36; i++) {
            if (!locked[i] && !sim[i].isEmpty() && ItemStack.areItemsAndComponentsEqual(sim[i], template)) {
                int space = maxStack - sim[i].getCount();
                if (space > 0) {
                    int add = Math.min(space, remaining);
                    sim[i].increment(add);
                    remaining -= add;
                    if (remaining <= 0) return true;
                }
            }
        }
        for (int i = 0; i < 36; i++) {
            if (!locked[i] && sim[i].isEmpty()) {
                int add = Math.min(maxStack, remaining);
                ItemStack newStack = template.copy();
                newStack.setCount(add);
                sim[i] = newStack;
                remaining -= add;
                if (remaining <= 0) return true;
            }
        }
        return remaining <= 0;
    }
}
