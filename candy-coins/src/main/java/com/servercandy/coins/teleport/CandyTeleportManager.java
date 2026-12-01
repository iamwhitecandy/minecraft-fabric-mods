package com.servercandy.coins.teleport;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.servercandy.coins.util.LuckPermsHelper;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CandyTeleportManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyTeleport");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final CandyTeleportManager INSTANCE = new CandyTeleportManager();

    public static CandyTeleportManager getInstance() {
        return INSTANCE;
    }

    public static class LocationData {
        public String world;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float pitch;

        public LocationData() {}

        public LocationData(ServerPlayerEntity player) {
            this.world = player.getServerWorld().getRegistryKey().getValue().toString();
            this.x = player.getX();
            this.y = player.getY();
            this.z = player.getZ();
            this.yaw = player.getYaw();
            this.pitch = player.getPitch();
        }

        public LocationData(String world, double x, double y, double z, float yaw, float pitch) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    public record TpaRequest(UUID senderUuid, String senderName, UUID targetUuid, long expiresAt) {}

    // Map: Player UUID -> (Home Name -> Location)
    private final Map<UUID, Map<String, LocationData>> homes = new ConcurrentHashMap<>();
    // Map: Warp Name -> Location
    private final Map<String, LocationData> warps = new ConcurrentHashMap<>();
    // Pending TPA requests: Target UUID -> Request
    private final Map<UUID, TpaRequest> pendingTpa = new ConcurrentHashMap<>();

    public static final int WARMUP_SECONDS = 15;
    public static final int WARMUP_TICKS = WARMUP_SECONDS * 20;

    public static class WarmupTask {
        public final UUID playerUuid;
        public final String worldId;
        public final double startX, startY, startZ;
        public final LocationData destination;
        public final UUID targetPlayerUuid;
        public final String destinationName;
        public int ticksRemaining;

        public WarmupTask(UUID playerUuid, String worldId, double startX, double startY, double startZ,
                          LocationData destination, UUID targetPlayerUuid, String destinationName, int ticksRemaining) {
            this.playerUuid = playerUuid;
            this.worldId = worldId;
            this.startX = startX;
            this.startY = startY;
            this.startZ = startZ;
            this.destination = destination;
            this.targetPlayerUuid = targetPlayerUuid;
            this.destinationName = destinationName;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private final Map<UUID, WarmupTask> activeWarmups = new ConcurrentHashMap<>();

    private Path homesFile;
    private Path warpsFile;

    private CandyTeleportManager() {}

    public void init() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            homesFile = configDir.resolve("candy_homes.json");
            warpsFile = configDir.resolve("candy_warps.json");
            loadHomes();
            loadWarps();

            if (!warps.containsKey("safezone")) {
                warps.put("safezone", new LocationData("minecraft:overworld", 283.5, 75.0, 1028.5, 0f, 0f));
                saveWarps();
            }

            ServerTickEvents.END_SERVER_TICK.register(this::tick);

            ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
                if (damageTaken > 0 && entity instanceof ServerPlayerEntity player) {
                    if (hasActiveWarmup(player.getUuid())) {
                        cancelWarmup(player, "§c✖ Телепортация отменена: вы получили урон!");
                    }
                }
            });

            ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
                activeWarmups.remove(handler.getPlayer().getUuid());
            });
        } catch (Throwable t) {
            LOGGER.error("[CandyTeleport] Failed to init: {}", t.getMessage());
        }
    }

    public synchronized void loadHomes() {
        if (homesFile == null || !Files.exists(homesFile)) return;
        try {
            String json = Files.readString(homesFile);
            Map<UUID, Map<String, LocationData>> map = GSON.fromJson(json, new TypeToken<Map<UUID, Map<String, LocationData>>>(){}.getType());
            if (map != null) {
                homes.clear();
                homes.putAll(map);
            }
        } catch (Exception e) {
            LOGGER.error("[CandyTeleport] Error loading homes: {}", e.getMessage());
        }
    }

    public synchronized void saveHomes() {
        if (homesFile == null) return;
        try {
            Path tmp = homesFile.resolveSibling("candy_homes.json.tmp");
            Files.writeString(tmp, GSON.toJson(homes));
            Files.move(tmp, homesFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOGGER.error("[CandyTeleport] Error saving homes: {}", e.getMessage());
        }
    }

    public synchronized void loadWarps() {
        if (warpsFile == null || !Files.exists(warpsFile)) return;
        try {
            String json = Files.readString(warpsFile);
            Map<String, LocationData> map = GSON.fromJson(json, new TypeToken<Map<String, LocationData>>(){}.getType());
            if (map != null) {
                warps.clear();
                warps.putAll(map);
            }
        } catch (Exception e) {
            LOGGER.error("[CandyTeleport] Error loading warps: {}", e.getMessage());
        }
    }

    public synchronized void saveWarps() {
        if (warpsFile == null) return;
        try {
            Path tmp = warpsFile.resolveSibling("candy_warps.json.tmp");
            Files.writeString(tmp, GSON.toJson(warps));
            Files.move(tmp, warpsFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOGGER.error("[CandyTeleport] Error saving warps: {}", e.getMessage());
        }
    }

    public int getMaxHomes(ServerPlayerEntity player) {
        if (player == null) return 0;
        if (player.hasPermissionLevel(2)) return 100;

        if (LuckPermsHelper.hasPermission(player, "candy.homes.3")
                || LuckPermsHelper.hasPermission(player, "candy.kit.deluxe")) {
            return 3;
        }
        if (LuckPermsHelper.hasPermission(player, "candy.homes.2")
                || LuckPermsHelper.hasPermission(player, "candy.kit.premium")) {
            return 2;
        }
        if (LuckPermsHelper.hasPermission(player, "candy.homes.1")
                || LuckPermsHelper.hasPermission(player, "candy.kit.vip")) {
            return 1;
        }
        return 0;
    }

    public boolean setHome(ServerPlayerEntity player, String name) {
        String homeName = (name == null || name.isBlank()) ? "home" : name.toLowerCase().trim();
        Map<String, LocationData> userHomes = homes.computeIfAbsent(player.getUuid(), u -> new ConcurrentHashMap<>());

        int maxHomes = getMaxHomes(player);
        if (userHomes.size() >= maxHomes && !userHomes.containsKey(homeName)) {
            return false;
        }

        userHomes.put(homeName, new LocationData(player));
        saveHomes();
        return true;
    }

    public LocationData getHome(ServerPlayerEntity player, String name) {
        String homeName = (name == null || name.isBlank()) ? "home" : name.toLowerCase().trim();
        Map<String, LocationData> userHomes = homes.get(player.getUuid());
        if (userHomes == null) return null;
        return userHomes.get(homeName);
    }

    public boolean deleteHome(ServerPlayerEntity player, String name) {
        String homeName = (name == null || name.isBlank()) ? "home" : name.toLowerCase().trim();
        Map<String, LocationData> userHomes = homes.get(player.getUuid());
        if (userHomes == null) return false;
        LocationData removed = userHomes.remove(homeName);
        if (removed != null) {
            saveHomes();
            return true;
        }
        return false;
    }

    public Set<String> getHomes(ServerPlayerEntity player) {
        Map<String, LocationData> userHomes = homes.get(player.getUuid());
        if (userHomes == null) return Collections.emptySet();
        return userHomes.keySet();
    }

    public void setWarp(String name, ServerPlayerEntity player) {
        String warpName = name.toLowerCase().trim();
        warps.put(warpName, new LocationData(player));
        saveWarps();
    }

    public boolean deleteWarp(String name) {
        String warpName = name.toLowerCase().trim();
        LocationData removed = warps.remove(warpName);
        if (removed != null) {
            saveWarps();
            return true;
        }
        return false;
    }

    public LocationData getWarp(String name) {
        if (name == null) return null;
        return warps.get(name.toLowerCase().trim());
    }

    public Set<String> getWarpNames() {
        return warps.keySet();
    }

    public void sendTpaRequest(ServerPlayerEntity sender, ServerPlayerEntity target) {
        long expires = Instant.now().getEpochSecond() + 60;
        pendingTpa.put(target.getUuid(), new TpaRequest(sender.getUuid(), sender.getName().getString(), target.getUuid(), expires));
    }

    public TpaRequest getPendingTpa(UUID targetUuid) {
        TpaRequest req = pendingTpa.get(targetUuid);
        if (req == null) return null;
        if (Instant.now().getEpochSecond() > req.expiresAt()) {
            pendingTpa.remove(targetUuid);
            return null;
        }
        return req;
    }

    public void removePendingTpa(UUID targetUuid) {
        pendingTpa.remove(targetUuid);
    }

    public boolean hasActiveWarmup(UUID uuid) {
        return activeWarmups.containsKey(uuid);
    }

    public void cancelWarmup(ServerPlayerEntity player, String reason) {
        if (player == null) return;
        WarmupTask task = activeWarmups.remove(player.getUuid());
        if (task != null) {
            player.sendMessage(Text.literal(reason), false);
            player.sendMessage(Text.literal(""), true);
            player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.0f);

            if (task.targetPlayerUuid != null && player.getServer() != null) {
                ServerPlayerEntity targetPlayer = player.getServer().getPlayerManager().getPlayer(task.targetPlayerUuid);
                if (targetPlayer != null && !targetPlayer.isDisconnected()) {
                    targetPlayer.sendMessage(Text.literal("§c[TPA] Телепортация игрока " + player.getName().getString() + " отменена (" + reason.replace("§c✖ ", "") + ")."), false);
                }
            }
        }
    }

    public boolean requestTeleport(ServerPlayerEntity player, LocationData destination, String destinationName) {
        return requestTeleport(player, destination, null, destinationName);
    }

    public boolean requestTeleport(ServerPlayerEntity player, LocationData destination, UUID targetPlayerUuid, String destinationName) {
        if (player == null) return false;

        // Bypass warmup for OP (level >= 2) or instant permission
        if (player.hasPermissionLevel(2) || LuckPermsHelper.hasPermission(player, "candy.teleport.instant")) {
            if (targetPlayerUuid != null && player.getServer() != null) {
                ServerPlayerEntity target = player.getServer().getPlayerManager().getPlayer(targetPlayerUuid);
                if (target == null || target.isDisconnected()) {
                    player.sendMessage(Text.literal("§c✖ Игрок назначения не в сети."), false);
                    return false;
                }
                destination = new LocationData(target);
            }
            teleport(player, destination);
            player.sendMessage(Text.literal("§a✔ Вы успешно перемещены " + destinationName + "!"), false);
            return true;
        }

        // Already warming up?
        WarmupTask existing = activeWarmups.get(player.getUuid());
        if (existing != null) {
            int sec = Math.max(1, (existing.ticksRemaining + 19) / 20);
            player.sendMessage(Text.literal("§eУ вас уже идёт телепортация! Осталось: §6" + sec + " §eсек."), false);
            return false;
        }

        String worldId = player.getServerWorld().getRegistryKey().getValue().toString();
        WarmupTask task = new WarmupTask(
                player.getUuid(),
                worldId,
                player.getX(),
                player.getY(),
                player.getZ(),
                destination,
                targetPlayerUuid,
                destinationName,
                WARMUP_TICKS
        );

        activeWarmups.put(player.getUuid(), task);

        player.sendMessage(Text.literal("§8========================================"), false);
        player.sendMessage(Text.literal("§e§l[Телепортация] §fВы будете перемещены " + destinationName + " через §615 секунд§f!"), false);
        player.sendMessage(Text.literal("§7Не двигайтесь и не получайте урон."), false);
        player.sendMessage(Text.literal("§8========================================"), false);
        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 0.9f, 1.2f);

        return true;
    }

    public void tick(MinecraftServer server) {
        if (activeWarmups.isEmpty()) return;

        Iterator<Map.Entry<UUID, WarmupTask>> iterator = activeWarmups.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, WarmupTask> entry = iterator.next();
            WarmupTask task = entry.getValue();

            ServerPlayerEntity player = server.getPlayerManager().getPlayer(task.playerUuid);
            if (player == null || player.isDisconnected()) {
                iterator.remove();
                continue;
            }

            if (!player.isAlive() || player.getHealth() <= 0.0f) {
                cancelWarmup(player, "§c✖ Телепортация отменена: смерть игрока!");
                iterator.remove();
                continue;
            }

            String currentWorld = player.getServerWorld().getRegistryKey().getValue().toString();
            if (!currentWorld.equals(task.worldId)) {
                cancelWarmup(player, "§c✖ Телепортация отменена: сменился мир!");
                iterator.remove();
                continue;
            }

            double dx = player.getX() - task.startX;
            double dy = player.getY() - task.startY;
            double dz = player.getZ() - task.startZ;
            if ((dx * dx + dy * dy + dz * dz) > 0.25) {
                cancelWarmup(player, "§c✖ Телепортация отменена: вы сдвинулись с места!");
                iterator.remove();
                continue;
            }

            task.ticksRemaining--;

            if (task.ticksRemaining % 20 == 0 || task.ticksRemaining <= 0) {
                int seconds = Math.max(0, (task.ticksRemaining + 19) / 20);
                if (seconds > 0) {
                    player.sendMessage(Text.literal("§eТелепортация " + task.destinationName + " через §6§l" + seconds + " §eсек... §7(не двигайтесь)"), true);
                    if (seconds <= 3 || seconds == 5 || seconds == 10 || seconds == 15) {
                        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), SoundCategory.PLAYERS, 0.8f, 1.4f);
                    }
                }
            }

            if (task.ticksRemaining <= 0) {
                iterator.remove();

                LocationData dest = task.destination;
                if (task.targetPlayerUuid != null) {
                    ServerPlayerEntity targetPlayer = server.getPlayerManager().getPlayer(task.targetPlayerUuid);
                    if (targetPlayer == null || targetPlayer.isDisconnected()) {
                        player.sendMessage(Text.literal("§c✖ Ошибка: игрок назначения вышел из сети."), false);
                        player.sendMessage(Text.literal(""), true);
                        continue;
                    }
                    dest = new LocationData(targetPlayer);
                }

                if (dest != null) {
                    teleport(player, dest);
                    player.sendMessage(Text.literal(""), true);
                    player.sendMessage(Text.literal("§a✔ Вы успешно перемещены " + task.destinationName + "!"), false);

                    if (task.targetPlayerUuid != null) {
                        ServerPlayerEntity targetPlayer = server.getPlayerManager().getPlayer(task.targetPlayerUuid);
                        if (targetPlayer != null && !targetPlayer.isDisconnected()) {
                            targetPlayer.playSoundToPlayer(SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                            targetPlayer.sendMessage(Text.literal("§a✔ К вам телепортировался игрок §b" + player.getName().getString() + "§a."), false);
                        }
                    }
                }
            }
        }
    }

    public static boolean teleport(ServerPlayerEntity player, LocationData loc) {
        if (player == null || loc == null) return false;
        try {
            Identifier worldId = Identifier.of(loc.world);
            RegistryKey<net.minecraft.world.World> key = RegistryKey.of(RegistryKeys.WORLD, worldId);
            ServerWorld targetWorld = player.getServer().getWorld(key);
            if (targetWorld == null) targetWorld = player.getServerWorld();

            player.teleport(targetWorld, loc.x, loc.y, loc.z, loc.yaw, loc.pitch);
            player.playSoundToPlayer(SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            return true;
        } catch (Exception e) {
            LOGGER.error("[CandyTeleport] Failed to teleport player: {}", e.getMessage());
            return false;
        }
    }
}
