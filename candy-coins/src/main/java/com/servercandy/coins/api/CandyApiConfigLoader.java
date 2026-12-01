package com.servercandy.coins.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class CandyApiConfigLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("CandyApi");
    private static final String CONFIG_FILE = "candy_api.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configDir;
    private static CandyApiConfig activeConfig = new CandyApiConfig();

    public static void setConfigDir(Path dir) {
        configDir = dir;
    }

    public static CandyApiConfig get() {
        return activeConfig;
    }

    public static boolean loadFromConfig() {
        if (configDir == null) {
            activeConfig = new CandyApiConfig();
            return false;
        }

        Path configFile = configDir.resolve(CONFIG_FILE);
        if (!Files.exists(configFile)) {
            activeConfig = new CandyApiConfig();
            saveConfig(configFile, activeConfig);
            return false;
        }

        try {
            String json = Files.readString(configFile, StandardCharsets.UTF_8);
            CandyApiConfig loaded = GSON.fromJson(json, CandyApiConfig.class);
            if (loaded != null) {
                activeConfig = loaded;
                LOGGER.info("[CandyApi] Loaded API config from {}", configFile);
                return true;
            }
        } catch (Exception e) {
            LOGGER.error("[CandyApi] Failed to read {}: {}. Using default config.", configFile, e.getMessage());
        }

        activeConfig = new CandyApiConfig();
        return false;
    }

    public static void saveConfig(Path configFile, CandyApiConfig config) {
        try {
            String json = GSON.toJson(config);
            Files.createDirectories(configFile.getParent());
            Files.writeString(configFile, json, StandardCharsets.UTF_8);
            LOGGER.info("[CandyApi] Saved default API config to {}", configFile);
        } catch (IOException e) {
            LOGGER.error("[CandyApi] Failed to save {}: {}", configFile, e.getMessage());
        }
    }
}
