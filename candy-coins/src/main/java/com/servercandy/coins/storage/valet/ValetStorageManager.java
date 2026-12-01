package com.servercandy.coins.storage.valet;

import com.servercandy.coins.CandyCoinsMod;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ValetStorageManager {
    private static final Map<UUID, PlayerGarageData> GARAGE_CACHE = new ConcurrentHashMap<>();
    private static Path storageDirectory;

    public static void init(MinecraftServer server) {
        Path root = server.getSavePath(WorldSavePath.ROOT);
        storageDirectory = root.resolve("candy_storage").resolve("garages");
        try {
            Files.createDirectories(storageDirectory);
            CandyCoinsMod.LOGGER.info("[CandyValet] Storage directory initialized at {}", storageDirectory);
        } catch (IOException e) {
            CandyCoinsMod.LOGGER.error("[CandyValet] Failed to create storage dir: {}", e.getMessage());
        }
    }

    public static PlayerGarageData getOrCreateGarage(UUID playerUuid) {
        if (GARAGE_CACHE.containsKey(playerUuid)) {
            return GARAGE_CACHE.get(playerUuid);
        }

        PlayerGarageData data = new PlayerGarageData(playerUuid);
        if (storageDirectory != null) {
            Path file = storageDirectory.resolve(playerUuid.toString() + ".dat");
            if (Files.exists(file)) {
                try {
                    NbtCompound nbt = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
                    if (nbt != null) {
                        data.fromNbt(nbt);
                    }
                } catch (Exception e) {
                    CandyCoinsMod.LOGGER.error("[CandyValet] Failed to read garage data for {}: {}", playerUuid, e.getMessage());
                }
            }
        }

        GARAGE_CACHE.put(playerUuid, data);
        return data;
    }

    public static void saveGarage(PlayerGarageData data) {
        if (storageDirectory == null || data == null) return;
        try {
            Files.createDirectories(storageDirectory);
            Path file = storageDirectory.resolve(data.getPlayerUuid().toString() + ".dat");
            NbtCompound nbt = data.toNbt();
            NbtIo.writeCompressed(nbt, file);
            data.setDirty(false);
        } catch (Exception e) {
            CandyCoinsMod.LOGGER.error("[CandyValet] Failed to save garage for {}: {}", data.getPlayerUuid(), e.getMessage());
        }
    }

    public static void saveAll() {
        if (storageDirectory == null) return;
        int savedCount = 0;
        for (PlayerGarageData data : GARAGE_CACHE.values()) {
            if (data.isDirty()) {
                saveGarage(data);
                savedCount++;
            }
        }
        if (savedCount > 0) {
            CandyCoinsMod.LOGGER.info("[CandyValet] Saved {} dirty player garages.", savedCount);
        }
    }

    public static void clearCache() {
        GARAGE_CACHE.clear();
    }
}
