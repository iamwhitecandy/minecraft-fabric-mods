package com.servercandy.coins.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class CandyDatabaseConfigLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyDatabase");
    private static final String CONFIG_FILE = "candy_database.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configDir;
    private static CandyDatabaseConfig activeConfig = new CandyDatabaseConfig();

    public static void setConfigDir(Path dir) {
        configDir = dir;
    }

    public static CandyDatabaseConfig get() {
        return activeConfig;
    }

    public static boolean loadFromConfig() {
        if (configDir == null) {
            activeConfig = new CandyDatabaseConfig();
            return false;
        }

        Path configFile = configDir.resolve(CONFIG_FILE);
        if (!Files.exists(configFile)) {
            activeConfig = new CandyDatabaseConfig();
            saveConfig(configFile, activeConfig);
            return false;
        }

        try {
            String json = Files.readString(configFile, StandardCharsets.UTF_8);
            CandyDatabaseConfig loaded = GSON.fromJson(json, CandyDatabaseConfig.class);
            if (loaded != null) {
                activeConfig = loaded;
                LOGGER.info("[CandyDatabase] Loaded database config from {}", configFile);
                return true;
            }
        } catch (Exception e) {
            LOGGER.error("[CandyDatabase] Failed to read {}: {}. Using default config.", configFile, e.getMessage());
        }

        activeConfig = new CandyDatabaseConfig();
        return false;
    }

    public static void saveConfig(Path configFile, CandyDatabaseConfig config) {
        try {
            String json = GSON.toJson(config);
            Files.createDirectories(configFile.getParent());
            Files.writeString(configFile, json, StandardCharsets.UTF_8);
            LOGGER.info("[CandyDatabase] Saved default database config to {}", configFile);
        } catch (IOException e) {
            LOGGER.error("[CandyDatabase] Failed to save {}: {}", configFile, e.getMessage());
        }
    }
}
