package com.servercandy.coins.shop;

import com.servercandy.coins.CandyCoinsMod;
import java.nio.file.Path;
import java.util.*;

public class ShopRegistry {
    public static final List<ShopItem> ITEMS = new ArrayList<>();
    public static final Map<String, ShopItem> BY_ID = new LinkedHashMap<>();

    public static void init(Path configDir) {
        if (!ITEMS.isEmpty()) return;

        ShopConfigLoader.setConfigDir(configDir);
        ShopConfigLoader.loadFromConfig(ITEMS, BY_ID);

        CandyCoinsMod.LOGGER.info("[CandyShop] Registry initialized with {} items", ITEMS.size());
    }

    /**
     * For client-side initialization (no config dir available).
     */
    public static void init() {
        if (!ITEMS.isEmpty()) return;
        ShopConfigLoader.loadFromConfig(ITEMS, BY_ID);
    }

    /**
     * Sync directly from server JSON string without reading disk.
     */
    public static void loadFromJson(String json) {
        ShopConfigLoader.loadFromJsonString(json, ITEMS, BY_ID);
    }

    /**
     * Reload shop items from config. Returns the number of items loaded.
     */
    public static int reload() {
        ITEMS.clear();
        BY_ID.clear();
        ShopConfigLoader.loadFromConfig(ITEMS, BY_ID);
        CandyCoinsMod.LOGGER.info("[CandyShop] Registry reloaded with {} items", ITEMS.size());
        return ITEMS.size();
    }

    public static ShopItem getById(String id) {
        return BY_ID.get(id);
    }

    public static List<ShopItem> getByCategory(ShopCategory cat) {
        if (cat == ShopCategory.ALL) return Collections.unmodifiableList(ITEMS);
        List<ShopItem> list = new ArrayList<>();
        for (ShopItem it : ITEMS) {
            if (it.getCategory() == cat) list.add(it);
        }
        return list;
    }

    public static List<ShopItem> getForProfile(ShopProfile profile, ShopCategory cat) {
        if (profile == null) profile = ShopProfile.ALL;
        if (cat == null) cat = ShopCategory.ALL;

        if (profile == ShopProfile.ALL && cat == ShopCategory.ALL) {
            return Collections.unmodifiableList(ITEMS);
        }

        List<ShopItem> list = new ArrayList<>();
        for (ShopItem it : ITEMS) {
            if (!profile.allowsCategory(it.getCategory())) continue;
            if (cat == ShopCategory.ALL || it.getCategory() == cat) {
                list.add(it);
            }
        }
        return list;
    }
}
