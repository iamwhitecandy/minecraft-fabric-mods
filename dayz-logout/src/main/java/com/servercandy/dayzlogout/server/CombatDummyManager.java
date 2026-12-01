package com.servercandy.dayzlogout.server;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.servercandy.dayzlogout.DayZLogoutMod;
import com.servercandy.dayzlogout.entity.CombatDummyEntity;
import com.servercandy.dayzlogout.entity.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.ChunkPos;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CombatDummyManager {
    private static final CombatDummyManager INSTANCE = new CombatDummyManager();
    private static final Gson GSON = new Gson();

    private final Map<UUID, CombatDummyEntity> activeDummies = new ConcurrentHashMap<>();
    private final Set<UUID> deadPlayers = Collections.synchronizedSet(new HashSet<>());
    private final Map<UUID, Float> pendingHealthUpdates = new ConcurrentHashMap<>();

    private Path saveFilePath = null;

    public static CombatDummyManager getInstance() {
        return INSTANCE;
    }

    public void init(MinecraftServer server) {
        this.saveFilePath = server.getSavePath(WorldSavePath.ROOT).resolve("dayz_dead_players.json");
        loadDeadPlayers();
    }

    private void loadDeadPlayers() {
        if (saveFilePath == null) return;
        File file = saveFilePath.toFile();
        if (file.exists()) {
            try (FileReader reader = new FileReader(file)) {
                Type type = new TypeToken<Set<UUID>>(){}.getType();
                Set<UUID> set = GSON.fromJson(reader, type);
                if (set != null) {
                    deadPlayers.clear();
                    deadPlayers.addAll(set);
                }
            } catch (Exception e) {
                DayZLogoutMod.LOGGER.error("Failed to load dead players: ", e);
            }
        }
    }

    private void saveDeadPlayers() {
        if (saveFilePath == null) return;
        try (FileWriter writer = new FileWriter(saveFilePath.toFile())) {
            GSON.toJson(deadPlayers, writer);
        } catch (Exception e) {
            DayZLogoutMod.LOGGER.error("Failed to save dead players: ", e);
        }
    }

    public void spawnDummy(ServerPlayerEntity player) {
        if (player.isSpectator()) {
            return;
        }

        ServerWorld world = player.getServerWorld();
        if (world == null) {
            DayZLogoutMod.LOGGER.warn("Cannot spawn combat dummy: player world is null!");
            return;
        }

        CombatDummyEntity dummy = new CombatDummyEntity(ModEntities.COMBAT_DUMMY, world);
        dummy.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
        dummy.setHeadYaw(player.getHeadYaw());
        dummy.setBodyYaw(player.getBodyYaw());
        dummy.initFromPlayer(player);

        ChunkPos chunkPos = dummy.getChunkPos();
        world.setChunkForced(chunkPos.x, chunkPos.z, true);
        dummy.setForcedChunkPos(chunkPos);

        boolean spawned = world.spawnEntity(dummy);
        if (spawned) {
            activeDummies.put(player.getUuid(), dummy);
            DayZLogoutMod.LOGGER.info("Combat dummy successfully spawned for disconnected player: {} at ({}, {}, {})",
                    player.getName().getString(), dummy.getX(), dummy.getY(), dummy.getZ());
        } else {
            world.setChunkForced(chunkPos.x, chunkPos.z, false);
            DayZLogoutMod.LOGGER.error("Failed to spawn combat dummy into world for: {}", player.getName().getString());
        }
    }

    public void onDummyExpired(CombatDummyEntity dummy) {
        UUID uuid = dummy.getOwnerUuid();
        if (uuid != null) {
            activeDummies.remove(uuid);
            pendingHealthUpdates.put(uuid, dummy.getHealth());
            DayZLogoutMod.LOGGER.info("Combat dummy expired safely for UUID: {}", uuid);
        }
    }

    public void onDummyKilled(CombatDummyEntity dummy) {
        UUID uuid = dummy.getOwnerUuid();
        if (uuid != null) {
            activeDummies.remove(uuid);
            deadPlayers.add(uuid);
            saveDeadPlayers();
            DayZLogoutMod.LOGGER.warn("Combat dummy was killed for UUID: {}", uuid);
        }
    }

    public void onPlayerJoin(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();

        if (deadPlayers.remove(uuid)) {
            saveDeadPlayers();
            player.getInventory().clear();
            player.setHealth(0.0f);
            player.damage(player.getServerWorld().getDamageSources().genericKill(), 1000.0f);
            player.sendMessage(Text.translatable("dayzlogout.dummy.killed").formatted(Formatting.RED, Formatting.BOLD), false);
            return;
        }

        CombatDummyEntity dummy = activeDummies.remove(uuid);
        if (dummy != null && dummy.isAlive()) {
            player.setHealth(dummy.getHealth());
            if (dummy.getWorld() instanceof ServerWorld dummyWorld) {
                player.teleport(dummyWorld, dummy.getX(), dummy.getY(), dummy.getZ(), dummy.getYaw(), dummy.getPitch());
            }
            dummy.releaseChunk();
            dummy.discard();
            return;
        }

        if (player.getServer() != null) {
            for (ServerWorld world : player.getServer().getWorlds()) {
                for (Entity entity : world.iterateEntities()) {
                    if (entity instanceof CombatDummyEntity loadedDummy && uuid.equals(loadedDummy.getOwnerUuid())) {
                        player.setHealth(loadedDummy.getHealth());
                        player.teleport(world, loadedDummy.getX(), loadedDummy.getY(), loadedDummy.getZ(), loadedDummy.getYaw(), loadedDummy.getPitch());
                        loadedDummy.releaseChunk();
                        loadedDummy.discard();
                        return;
                    }
                }
            }
        }

        Float savedHp = pendingHealthUpdates.remove(uuid);
        if (savedHp != null) {
            player.setHealth(Math.min(player.getMaxHealth(), savedHp));
        }
    }
}
