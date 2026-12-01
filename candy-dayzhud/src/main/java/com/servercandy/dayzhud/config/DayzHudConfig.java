package com.servercandy.dayzhud.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class DayzHudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("candy_dayzhud.json").toFile();

    private static DayzHudConfig INSTANCE;

    public enum Anchor {
        BOTTOM_RIGHT,
        BOTTOM_CENTER,
        BOTTOM_LEFT,
        TOP_RIGHT
    }

    public enum TempDisplayMode {
        AUTO_HIDE,       // Completely hidden when comfortable, appears only when cold/hot (most subtle)
        SUBTLE_ALWAYS,   // Faint outline at 30% alpha when comfortable, lights up when cold/hot
        ALWAYS           // Always visible
    }

    public enum Orientation {
        VERTICAL,
        HORIZONTAL
    }

    public Orientation orientation = Orientation.VERTICAL;
    public Anchor hudAnchor = Anchor.BOTTOM_RIGHT;
    public int xOffset = 0;
    public int yOffset = 0;
    public float scale = 1.0f;
    public boolean showChevrons = true;
    public boolean hideVanillaXp = true;
    public boolean hideVanillaStatusBars = true;
    public boolean showArmorWhenZero = true;
    public boolean enableCriticalPulse = true;
    public boolean showDarkBadgeBackground = true;
    public boolean showTemperature = false;
    public TempDisplayMode temperatureMode = TempDisplayMode.AUTO_HIDE;
    public boolean hideNametagsThroughBlocks = true;
    public double maxNametagDistance = 20.0;

    public static DayzHudConfig get() {
        if (INSTANCE == null) {
            load();
        }
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, DayzHudConfig.class);
                if (INSTANCE != null) {
                    return;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        INSTANCE = new DayzHudConfig();
        save();
    }

    public static void save() {
        if (INSTANCE == null) {
            INSTANCE = new DayzHudConfig();
        }
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
