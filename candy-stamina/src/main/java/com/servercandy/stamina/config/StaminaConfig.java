package com.servercandy.stamina.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class StaminaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "candy_stamina.json");
    private static StaminaConfig INSTANCE = new StaminaConfig();

    public float maxStamina = 100.0f;
    public float jumpCost = 20.0f;
    public float sprintDrainPerSecond = 5.0f;
    public float regenRatePerSecond = 15.0f;
    public float restRegenRatePerSecond = 20.0f;
    public int regenDelayTicks = 15;
    public float minStaminaToJump = 8.0f;
    public float minStaminaToSprint = 5.0f;

    public float punchCost = 12.0f;
    public float minStaminaToPunch = 10.0f;
    public boolean onlyEmptyHandPunch = false;

    // Excluded mods and items (never consume punch stamina, never blocked)
    public java.util.List<String> ignoredMods = new java.util.ArrayList<>(java.util.List.of("pointblank", "tacz", "cgm"));
    public java.util.List<String> ignoredItems = new java.util.ArrayList<>(java.util.List.of("minecraft:bow", "minecraft:crossbow", "minecraft:trident"));

    public float wallJumpCost = 18.0f;
    public float wallClingDrainPerSecond = 16.0f;
    public float doubleJumpCost = 20.0f;

    public boolean hudAutoHide = true;
    public int hudXOffset = 0;
    public int hudYOffset = 0;

    public static StaminaConfig get() {
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, StaminaConfig.class);
                if (INSTANCE == null) {
                    INSTANCE = new StaminaConfig();
                }
            } catch (Exception e) {
                INSTANCE = new StaminaConfig();
            }
        }
        INSTANCE.validate();
        save();
    }

    public void validate() {
        if (maxStamina <= 0) maxStamina = 100.0f;
        if (jumpCost <= 0) jumpCost = 20.0f;
        if (sprintDrainPerSecond <= 0) sprintDrainPerSecond = 5.0f;
        if (regenRatePerSecond <= 0) regenRatePerSecond = 15.0f;
        if (restRegenRatePerSecond <= 0) restRegenRatePerSecond = 20.0f;
        if (regenDelayTicks <= 0) regenDelayTicks = 15;
        if (minStaminaToJump <= 0) minStaminaToJump = 8.0f;
        if (minStaminaToSprint <= 0) minStaminaToSprint = 5.0f;
        if (punchCost <= 0) punchCost = 12.0f;
        if (minStaminaToPunch <= 0) minStaminaToPunch = 10.0f;
        if (wallJumpCost <= 0) wallJumpCost = 18.0f;
        if (wallClingDrainPerSecond <= 0) wallClingDrainPerSecond = 16.0f;
        if (doubleJumpCost <= 0) doubleJumpCost = 20.0f;
        if (ignoredMods == null) {
            ignoredMods = new ArrayList<>(List.of("pointblank", "tacz", "cgm"));
        }
        if (ignoredItems == null) {
            ignoredItems = new ArrayList<>(List.of("minecraft:bow", "minecraft:crossbow", "minecraft:trident"));
        }
    }

    public static boolean isItemExcluded(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        Identifier id = Registries.ITEM.getId(stack.getItem());
        String namespace = id.getNamespace().toLowerCase();
        String path = id.getPath().toLowerCase();
        String fullId = id.toString().toLowerCase();

        StaminaConfig config = get();

        if (config.ignoredMods != null) {
            for (String modId : config.ignoredMods) {
                if (modId != null && !modId.isBlank() && namespace.equalsIgnoreCase(modId.trim())) {
                    return true;
                }
            }
        }

        if (config.ignoredItems != null) {
            for (String itemPattern : config.ignoredItems) {
                if (itemPattern != null && !itemPattern.isBlank()) {
                    String pattern = itemPattern.trim().toLowerCase();
                    if (pattern.contains(":")) {
                        if (fullId.equalsIgnoreCase(pattern)) {
                            return true;
                        }
                    } else {
                        if (path.equalsIgnoreCase(pattern) || path.contains(pattern)) {
                            return true;
                        }
                    }
                }
            }
        }

        if (path.contains("gun") || path.contains("rifle") || path.contains("pistol") ||
            path.contains("shotgun") || path.contains("sniper") || path.contains("revolver") ||
            path.contains("smg") || path.contains("firearm")) {
            return true;
        }

        return false;
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException ignored) {}
    }
}
