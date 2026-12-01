package com.customspawn.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ConfigManager {
    public static final Logger LOGGER = LoggerFactory.getLogger("CustomSpawnConfig");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("customspawn.json").toFile();
    private static ModConfig config;

    public static ModConfig getConfig() {
        if (config == null) {
            loadConfig();
        }
        return config;
    }

    public static void loadConfig() {
        if (!CONFIG_FILE.exists()) {
            config = new ModConfig();
            config.spawnPoints.add(new ModConfig.SpawnPoint("Default Spawn", "minecraft:overworld", 0.0, 70.0, 0.0, 20, 0.0f, 0.0f));
            saveConfig();
            LOGGER.info("Created default configuration at {}", CONFIG_FILE.getAbsolutePath());
            return;
        }

        try (FileReader reader = new FileReader(CONFIG_FILE)) {
            config = GSON.fromJson(reader, ModConfig.class);
            if (config == null) {
                config = new ModConfig();
            }
            LOGGER.info("Loaded configuration with {} spawn point(s)", config.spawnPoints.size());
        } catch (IOException e) {
            LOGGER.error("Failed to load config file {}, using defaults", CONFIG_FILE.getAbsolutePath(), e);
            config = new ModConfig();
        }
    }

    public static boolean saveConfig() {
        try {
            File parent = CONFIG_FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(config, writer);
                LOGGER.info("Successfully saved configuration to {}", CONFIG_FILE.getAbsolutePath());
                return true;
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save config file {}", CONFIG_FILE.getAbsolutePath(), e);
            return false;
        }
    }
}
