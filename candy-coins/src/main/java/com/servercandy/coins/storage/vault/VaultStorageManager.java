package com.servercandy.coins.storage.vault;

import com.servercandy.coins.CandyCoinsMod;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VaultStorageManager {
    private static final Map<UUID, PlayerVaultData> VAULT_CACHE = new ConcurrentHashMap<>();
    private static Path storageDirectory;

    public static void init(MinecraftServer server) {
        Path root = server.getSavePath(WorldSavePath.ROOT);
        storageDirectory = root.resolve("candy_storage").resolve("vaults");
        try {
            Files.createDirectories(storageDirectory);
            CandyCoinsMod.LOGGER.info("[CandyVault] Storage directory initialized at {}", storageDirectory);
        } catch (IOException e) {
            CandyCoinsMod.LOGGER.error("[CandyVault] Failed to create storage dir: {}", e.getMessage());
        }
    }

    public static PlayerVaultData getOrCreateVault(UUID playerUuid, RegistryWrapper.WrapperLookup registries) {
        if (VAULT_CACHE.containsKey(playerUuid)) {
            return VAULT_CACHE.get(playerUuid);
        }

        PlayerVaultData data = new PlayerVaultData(playerUuid);
        if (storageDirectory != null) {
            Path file = storageDirectory.resolve(playerUuid.toString() + ".dat");
            if (Files.exists(file)) {
                try {
                    NbtCompound nbt = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
                    if (nbt != null) {
                        data.fromNbt(nbt, registries);
                    }
                } catch (Exception e) {
                    CandyCoinsMod.LOGGER.error("[CandyVault] Failed to read vault data for {}: {}", playerUuid, e.getMessage());
                }
            }
        }

        VAULT_CACHE.put(playerUuid, data);
        return data;
    }

    public static void saveVault(PlayerVaultData data, RegistryWrapper.WrapperLookup registries) {
        if (storageDirectory == null || data == null) return;
        try {
            Files.createDirectories(storageDirectory);
            Path file = storageDirectory.resolve(data.getPlayerUuid().toString() + ".dat");
            NbtCompound nbt = data.toNbt(registries);
            NbtIo.writeCompressed(nbt, file);
            data.setDirty(false);
        } catch (Exception e) {
            CandyCoinsMod.LOGGER.error("[CandyVault] Failed to save vault for {}: {}", data.getPlayerUuid(), e.getMessage());
        }
    }

    public static void saveAll(RegistryWrapper.WrapperLookup registries) {
        if (storageDirectory == null) return;
        int savedCount = 0;
        for (PlayerVaultData data : VAULT_CACHE.values()) {
            if (data.isDirty()) {
                saveVault(data, registries);
                savedCount++;
            }
        }
        if (savedCount > 0) {
            CandyCoinsMod.LOGGER.info("[CandyVault] Saved {} dirty player vaults.", savedCount);
        }
    }

    public static void clearCache() {
        VAULT_CACHE.clear();
    }
}
