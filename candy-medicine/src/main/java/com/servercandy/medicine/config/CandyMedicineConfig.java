package com.servercandy.medicine.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.servercandy.medicine.CandyMedicineMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class CandyMedicineConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("candy_medicine.json").toFile();

    public int bleedingDurationTicks = 2400;             // Legacy default duration per wound (2400 ticks = 120 sec)
    public int bleedingDurationMinTicks = 1200;          // Minimum duration per wound with spread (1200 ticks = 60 sec)
    public int bleedingDurationMaxTicks = 3000;          // Maximum duration per wound with spread (3000 ticks = 150 sec)
    public boolean hideBleedingDuration = true;          // Hide duration countdown timer for bleeding
    public int bleedingDamageIntervalTicks = 60;         // Damage tick interval (60 ticks = 3 sec)
    public float bleedingDamagePerWound = 0.5f;          // Damage per wound per tick (0.5 = 0.25 heart)
    public float bleedingBaseChance = 0.15f;             // Reduced base chance of bleeding on damage (0.15 = 15%)
    public float bleedingChancePerDamage = 0.05f;        // Extra chance per point of damage (0.05 = 5%)
    public float bleedingMaxChance = 0.65f;              // Maximum bleeding chance (0.65 = 65%)
    public int bleedingMaxWounds = 10;                   // Maximum concurrent bleeding wounds

    public int fractureDurationTicks = 3600;             // Duration of broken leg (3600 ticks = 3 min)
    public float fractureBaseChance = 0.15f;             // Base chance of fracture on fall damage
    public float fractureGuaranteedThreshold = 7.0f;     // Fall damage amount where chance reaches 100%
    public double fractureSpeedModifier = -0.60;         // Speed multiplier (-0.60 = -60%)
    public double fractureJumpModifier = -0.30;          // Jump multiplier (-0.30 = -30%)
    public boolean fracturePreventSprint = true;         // Prevent sprinting while having broken leg

    public int bandageUseTimeTicks = 30;                 // Bandage application time (30 ticks = 1.5 sec)
    public float bandageHealAmount = 2.0f;               // Health restored per bandage (2.0 = 1 heart)
    public int morphineUseTimeTicks = 20;                // Morphine injection time (20 ticks = 1.0 sec)

    public boolean metabolismEnabled = true;               // Enable DayZ metabolism and custom natural regeneration thresholds
    public float passiveHungerExhaustionPerSecond = 0.015f; // Slower steady calorie burn (0.015 / sec = 1 hunger point every ~260 sec)
    public float passiveThirstExhaustionPerSecond = 0.015f; // Slower steady water burn (0.015 / sec = 1 thirst point every ~530 sec at 8.0 threshold)
    public int slowRegenIntervalTicks = 80;                // Health regen interval (standard vanilla / TAN = 80 ticks / 4.0 sec, customizable)
    public int minFoodLevelToRegen = 6;                    // Minimum food level required for natural regeneration (default 6 = 3 drumsticks)
    public int minThirstLevelToRegen = 6;                  // Minimum thirst level required for natural regeneration (default 6 = 3 droplets)

    public static CandyMedicineConfig INSTANCE = new CandyMedicineConfig();

    public static CandyMedicineConfig get() {
        if (INSTANCE == null) {
            INSTANCE = new CandyMedicineConfig();
        }
        return INSTANCE;
    }

    public static void load() {
        if (!CONFIG_FILE.exists()) {
            INSTANCE = new CandyMedicineConfig();
            save();
            return;
        }

        try (FileReader reader = new FileReader(CONFIG_FILE, StandardCharsets.UTF_8)) {
            CandyMedicineConfig loaded = GSON.fromJson(reader, CandyMedicineConfig.class);
            if (loaded != null) {
                if (loaded.bleedingDurationMinTicks <= 0) loaded.bleedingDurationMinTicks = 1200;
                if (loaded.bleedingDurationMaxTicks <= 0) loaded.bleedingDurationMaxTicks = 3000;
                INSTANCE = loaded;
            } else {
                INSTANCE = new CandyMedicineConfig();
            }
        } catch (Exception e) {
            CandyMedicineMod.LOGGER.error("Failed to read candy_medicine.json config, falling back to defaults", e);
            INSTANCE = new CandyMedicineConfig();
        }
        save(); // Resave to update with any new fields
    }

    public static void save() {
        try {
            File parent = CONFIG_FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            try (FileWriter writer = new FileWriter(CONFIG_FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            CandyMedicineMod.LOGGER.error("Failed to save candy_medicine.json config", e);
        }
    }
}
