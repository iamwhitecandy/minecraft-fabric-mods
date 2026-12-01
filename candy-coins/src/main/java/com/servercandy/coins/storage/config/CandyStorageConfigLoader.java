package com.servercandy.coins.storage.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.servercandy.coins.CandyCoinsMod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class CandyStorageConfigLoader {
    private static final String CONFIG_FILE = "candy_storage.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configDir;
    private static CandyStorageConfig activeConfig = new CandyStorageConfig();
    private static String rawJsonCache = "";

    public static void setConfigDir(Path dir) {
        configDir = dir;
    }

    public static CandyStorageConfig get() {
        return activeConfig;
    }

    public static String getRawJson() {
        return rawJsonCache;
    }

    public static boolean loadFromConfig() {
        if (configDir == null) {
            activeConfig = new CandyStorageConfig();
            rawJsonCache = GSON.toJson(activeConfig);
            return false;
        }

        Path configFile = configDir.resolve(CONFIG_FILE);
        if (!Files.exists(configFile)) {
            activeConfig = new CandyStorageConfig();
            saveConfig(configFile, activeConfig);
            return false;
        }

        try {
            String json = Files.readString(configFile, StandardCharsets.UTF_8);
            CandyStorageConfig loaded = GSON.fromJson(json, CandyStorageConfig.class);
            if (loaded != null) {
                activeConfig = loaded;
                rawJsonCache = json;
                CandyCoinsMod.LOGGER.info("[CandyStorage] Loaded storage config from {}", configFile);
                return true;
            }
        } catch (Exception e) {
            CandyCoinsMod.LOGGER.error("[CandyStorage] Failed to read {}: {}. Using default config.", configFile, e.getMessage());
        }

        activeConfig = new CandyStorageConfig();
        rawJsonCache = GSON.toJson(activeConfig);
        return false;
    }

    public static void saveConfig(Path configFile, CandyStorageConfig config) {
        try {
            String json = GSON.toJson(config);
            rawJsonCache = json;
            Files.createDirectories(configFile.getParent());
            Files.writeString(configFile, json, StandardCharsets.UTF_8);
            CandyCoinsMod.LOGGER.info("[CandyStorage] Saved default storage config to {}", configFile);
        } catch (IOException e) {
            CandyCoinsMod.LOGGER.error("[CandyStorage] Failed to save {}: {}", configFile, e.getMessage());
        }
    }

    public static void loadFromJsonString(String json) {
        if (json == null || json.trim().isEmpty()) return;
        try {
            CandyStorageConfig loaded = GSON.fromJson(json, CandyStorageConfig.class);
            if (loaded != null) {
                activeConfig = loaded;
                rawJsonCache = json;
            }
        } catch (Exception e) {
            CandyCoinsMod.LOGGER.error("[CandyStorage] Failed to parse synced config: {}", e.getMessage());
        }
    }
}
