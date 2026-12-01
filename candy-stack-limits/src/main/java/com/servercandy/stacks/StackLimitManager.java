package com.servercandy.stacks;

import com.servercandy.stacks.config.StackLimitConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StackLimitManager {
    private static final Map<Item, Integer> CACHE = new ConcurrentHashMap<>();
    private static boolean initialized = false;

    public static void initialize() {
        CACHE.clear();
        StackLimitConfig config = StackLimitConfig.get();

        for (Item item : Registries.ITEM) {
            int max = computeMaxStack(item, config);
            CACHE.put(item, max);
        }
        initialized = true;
    }

    public static int getMaxStack(Item item) {
        if (!initialized) {
            initialize();
        }
        return CACHE.getOrDefault(item, -1);
    }

    private static int computeMaxStack(Item item, StackLimitConfig config) {
        Identifier id = Registries.ITEM.getId(item);
        if (id == null) return -1;

        String namespace = id.getNamespace();
        String path = id.getPath();
        String fullId = id.toString();

        if (config.ignoredModNamespaces.contains(namespace)) {
            return -1;
        }

        if (config.customOverrides.containsKey(fullId)) {
            return config.customOverrides.get(fullId);
        }

        if (isDrinkOrBottle(item, path)) {
            if (config.allowWaterBottleStacking) {
                return config.drinkMaxStack;
            }
        }

        if (isFood(item)) {
            return config.foodMaxStack;
        }

        if (isResource(item, path)) {
            return config.resourceMaxStack;
        }

        return -1;
    }

    private static boolean isDrinkOrBottle(Item item, String path) {
        if (item instanceof PotionItem) return true;
        if (item == Items.GLASS_BOTTLE) return true;
        if (item == Items.HONEY_BOTTLE) return true;
        if (path.contains("bottle") || path.contains("juice") || path.contains("purified_water") || path.contains("canteen")) {
            return true;
        }
        return false;
    }

    private static boolean isFood(Item item) {
        return item.getComponents().contains(DataComponentTypes.FOOD);
    }

    private static boolean isResource(Item item, String path) {
        if (path.endsWith("_ingot") || path.endsWith("_nugget") || path.startsWith("raw_")) {
            return true;
        }

        if (path.equals("coal") || path.equals("charcoal") || path.equals("diamond") ||
            path.equals("emerald") || path.equals("lapis_lazuli") || path.equals("redstone") ||
            path.equals("amethyst_shard") || path.equals("quartz") || path.equals("netherite_scrap") ||
            path.equals("prismarine_shard") || path.equals("prismarine_crystals") || path.equals("echo_shard")) {
            return true;
        }

        if (path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_stem") ||
            path.endsWith("_hyphae") || path.endsWith("_planks") || path.equals("stick") ||
            path.equals("bamboo")) {
            return true;
        }

        if (path.equals("cobblestone") || path.equals("stone") || path.equals("andesite") ||
            path.equals("diorite") || path.equals("granite") || path.equals("deepslate") ||
            path.equals("cobbled_deepslate") || path.equals("tuff") || path.equals("calcite") ||
            path.equals("obsidian") || path.equals("crying_obsidian") || path.equals("gravel") ||
            path.equals("sand") || path.equals("red_sand") || path.equals("dirt") ||
            path.equals("clay_ball") || path.equals("clay") || path.equals("brick") ||
            path.equals("bricks") || path.equals("nether_brick") || path.equals("nether_bricks") ||
            path.equals("mud") || path.equals("mud_bricks")) {
            return true;
        }

        if (path.equals("leather") || path.equals("feather") || path.equals("string") ||
            path.equals("gunpowder") || path.equals("paper") || path.equals("flint") ||
            path.equals("bone") || path.equals("bone_meal") || path.equals("slime_ball") ||
            path.equals("blaze_rod") || path.equals("blaze_powder") || path.equals("magma_cream") ||
            path.equals("ghast_tear") || path.equals("spider_eye") || path.equals("fermented_spider_eye") ||
            path.equals("rabbit_hide") || path.equals("rabbit_foot") || path.equals("scute") ||
            path.equals("turtle_scute") || path.equals("armadillo_scute") || path.equals("ink_sac") ||
            path.equals("glow_ink_sac") || path.equals("glowstone_dust") || path.equals("wheat") ||
            path.equals("sugar_cane") || path.equals("sugar")) {
            return true;
        }

        if (item instanceof BlockItem) {
            if (path.endsWith("_ore") || path.endsWith("_block") || path.contains("stone") ||
                path.contains("brick") || path.contains("wood") || path.contains("planks")) {
                return true;
            }
        }

        return false;
    }
}
