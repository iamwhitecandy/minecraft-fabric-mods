package com.dayz.zombies.config;

import com.dayz.zombies.DayZZombieSpawnerMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.HashMap;
import java.util.Map;

public class ZombieConfigManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static DayZZombiesConfig config = new DayZZombiesConfig();

    public static DayZZombiesConfig getConfig() {
        return config;
    }

    public static ZombieProfileConfig getProfile(String profileId) {
        if (config == null || config.profiles == null) {
            return ZombieProfileConfig.createDefaultProfile();
        }

        if (profileId != null && !profileId.trim().isEmpty()) {
            if (config.profiles.containsKey(profileId)) {
                return config.profiles.get(profileId);
            }

            for (Map.Entry<String, ZombieProfileConfig> entry : config.profiles.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(profileId)) {
                    return entry.getValue();
                }
            }
        }

        if (config.profiles.containsKey("_default")) {
            return config.profiles.get("_default");
        }
        if (config.profiles.containsKey("default")) {
            return config.profiles.get("default");
        }

        return ZombieProfileConfig.createDefaultProfile();
    }

    public static double getMaxGunshotRadius() {
        if (config == null) return 55.0;
        double maxRadius = config.gunshotNoiseRadius;
        if (config.profiles != null) {
            for (ZombieProfileConfig p : config.profiles.values()) {
                if (p != null) {
                    double r = p.getGunshotNoiseRadius(config);
                    if (r > maxRadius) {
                        maxRadius = r;
                    }
                }
            }
        }
        return maxRadius;
    }

    public static void load() {
        File configFile = FabricLoader.getInstance().getConfigDir().resolve("dayz_zombies.json").toFile();
        if (!configFile.exists()) {
            config = DayZZombiesConfig.createDefault();
            save();
            return;
        }

        try (FileReader reader = new FileReader(configFile)) {
            config = GSON.fromJson(reader, DayZZombiesConfig.class);
            if (config == null) {
                config = DayZZombiesConfig.createDefault();
            }
            if (config.profiles == null) {
                config.profiles = new HashMap<>();
            }
            if (!config.profiles.containsKey("_default") && !config.profiles.containsKey("default")) {
                config.profiles.put("_default", ZombieProfileConfig.createDefaultProfile());
            }
            DayZZombieSpawnerMod.LOGGER.info("DayZ Zombie Spawner config loaded successfully with {} profiles.", config.profiles.size());
        } catch (Exception e) {
            DayZZombieSpawnerMod.LOGGER.error("Failed to load DayZ Zombie Spawner config, using defaults.", e);
            config = DayZZombiesConfig.createDefault();
        }
    }

    public static void save() {
        File configFile = FabricLoader.getInstance().getConfigDir().resolve("dayz_zombies.json").toFile();
        try {
            if (configFile.getParentFile() != null) {
                configFile.getParentFile().mkdirs();
            }
            try (FileWriter writer = new FileWriter(configFile)) {
                GSON.toJson(config, writer);
            }
            DayZZombieSpawnerMod.LOGGER.info("DayZ Zombie Spawner config saved to {}", configFile.getAbsolutePath());
        } catch (Exception e) {
            DayZZombieSpawnerMod.LOGGER.error("Failed to save DayZ Zombie Spawner config.", e);
        }
    }
}
