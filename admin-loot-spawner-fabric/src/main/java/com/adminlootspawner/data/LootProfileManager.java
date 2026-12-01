package com.adminlootspawner.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.*;

public class LootProfileManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("adminlootspawner/profiles.json").toFile();

    private static final Map<String, LootProfile> PROFILES = new LinkedHashMap<>();

    public static void init() {
        loadProfiles();
        if (PROFILES.isEmpty()) {
            createDefaultProfiles();
            saveProfiles();
        }
    }

    public static Map<String, LootProfile> getProfiles() {
        return Collections.unmodifiableMap(PROFILES);
    }

    public static LootProfile getProfile(String id) {
        if (id == null) return getDefaultProfile();
        return PROFILES.getOrDefault(id, getDefaultProfile());
    }

    public static LootProfile getDefaultProfile() {
        if (!PROFILES.isEmpty()) {
            return PROFILES.values().iterator().next();
        }
        return new LootProfile("default", "Базовый лут", 0x33CCFF, 1800, 0.5, 1, 1, new ArrayList<>(), "minecraft:chests/simple_dungeon");
    }

    public static void addOrUpdateProfile(LootProfile profile) {
        PROFILES.put(profile.getId(), profile);
        saveProfiles();
    }

    public static void deleteProfile(String id) {
        PROFILES.remove(id);
        saveProfiles();
    }

    public static void setProfilesFromNetwork(List<LootProfile> list) {
        PROFILES.clear();
        for (LootProfile profile : list) {
            PROFILES.put(profile.getId(), profile);
        }
    }

    public static void loadProfiles() {
        if (!CONFIG_FILE.exists()) {
            return;
        }
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                Type type = new TypeToken<List<LootProfile>>() {}.getType();
                List<LootProfile> loaded = GSON.fromJson(reader, type);
                if (loaded != null) {
                    PROFILES.clear();
                    for (LootProfile p : loaded) {
                        PROFILES.put(p.getId(), p);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void saveProfiles() {
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(new ArrayList<>(PROFILES.values()), writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void createDefaultProfiles() {
        List<LootEntry> weapons = new ArrayList<>();
        weapons.add(new LootEntry("minecraft:iron_sword", 30, 1, 1));
        weapons.add(new LootEntry("minecraft:bow", 25, 1, 1));
        weapons.add(new LootEntry("minecraft:arrow", 40, 8, 32));
        weapons.add(new LootEntry("minecraft:shield", 20, 1, 1));
        weapons.add(new LootEntry("minecraft:diamond_sword", 5, 1, 1));
        PROFILES.put("weapons", new LootProfile("weapons", "Оружие и Стрелы", 0xFF4444, 900, 0.5, 1, 2, weapons, ""));

        List<LootEntry> food = new ArrayList<>();
        food.add(new LootEntry("minecraft:cooked_beef", 40, 2, 6));
        food.add(new LootEntry("minecraft:golden_carrot", 20, 1, 3));
        food.add(new LootEntry("minecraft:potion", 15, 1, 1));
        food.add(new LootEntry("minecraft:golden_apple", 5, 1, 1));
        PROFILES.put("medical", new LootProfile("medical", "Еда и Медицина", 0x44FF44, 600, 0.5, 1, 2, food, ""));

        List<LootEntry> valuable = new ArrayList<>();
        valuable.add(new LootEntry("minecraft:iron_ingot", 40, 2, 8));
        valuable.add(new LootEntry("minecraft:gold_ingot", 25, 1, 5));
        valuable.add(new LootEntry("minecraft:diamond", 10, 1, 3));
        valuable.add(new LootEntry("minecraft:emerald", 20, 2, 6));
        PROFILES.put("valuable", new LootProfile("valuable", "Ценные ресурсы", 0xFFDD33, 1200, 0.5, 1, 2, valuable, ""));

        PROFILES.put("dungeon", new LootProfile("dungeon", "Сундук Сокровищницы", 0x3388FF, 1800, 0.5, 1, 1, new ArrayList<>(), "minecraft:chests/simple_dungeon"));
    }
}
