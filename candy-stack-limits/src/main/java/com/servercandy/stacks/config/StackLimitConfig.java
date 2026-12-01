package com.servercandy.stacks.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.*;

public class StackLimitConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("candy_stack_limits.json").toFile();

    private static StackLimitConfig INSTANCE;

    public int foodMaxStack = 4;
    public int drinkMaxStack = 4;
    public int resourceMaxStack = 8;
    public boolean allowWaterBottleStacking = true;
    public List<String> ignoredModNamespaces = new ArrayList<>(List.of("pointblank"));
    public Map<String, Integer> customOverrides = new HashMap<>();

    public static StackLimitConfig get() {
        if (INSTANCE == null) {
            load();
        }
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, StackLimitConfig.class);
                if (INSTANCE != null) {
                    if (INSTANCE.ignoredModNamespaces == null) INSTANCE.ignoredModNamespaces = new ArrayList<>();
                    if (INSTANCE.customOverrides == null) INSTANCE.customOverrides = new HashMap<>();
                    return;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        INSTANCE = new StackLimitConfig();
        save();
    }

    public static void save() {
        if (INSTANCE == null) {
            INSTANCE = new StackLimitConfig();
        }
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
