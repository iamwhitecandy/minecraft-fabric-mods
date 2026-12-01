package com.servercandy.coins.shop;

import com.google.gson.*;
import com.servercandy.coins.CoinItem;
import com.servercandy.coins.CandyCoinsMod;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopConfigLoader {
    private static final String CONFIG_FILE = "candy_shop.json";
    private static Path configDir;
    private static String rawJsonCache = "";

    public static void setConfigDir(Path dir) {
        configDir = dir;
    }

    public static Path getConfigDir() {
        return configDir;
    }

    public static String getRawJson() {
        return rawJsonCache;
    }

    public static boolean loadFromJsonString(String json, List<ShopItem> items, Map<String, ShopItem> byId) {
        if (json == null || json.trim().isEmpty()) return false;
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            items.clear();
            byId.clear();
            rawJsonCache = json;

            int loaded = 0;
            int skipped = 0;

            if (root.has("items") && root.get("items").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("items");
                for (JsonElement el : arr) {
                    try {
                        ShopItem item = parseItem(el.getAsJsonObject());
                        if (item != null) {
                            items.add(item);
                            byId.put(item.getId(), item);
                            loaded++;
                        } else {
                            skipped++;
                        }
                    } catch (Exception e) {
                        CandyCoinsMod.LOGGER.warn("[CandyShop] Skipping invalid item entry: {}", e.getMessage());
                        skipped++;
                    }
                }
            }

            if (root.has("exchanges") && root.get("exchanges").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("exchanges");
                for (JsonElement el : arr) {
                    try {
                        ShopItem item = parseExchange(el.getAsJsonObject());
                        if (item != null) {
                            items.add(item);
                            byId.put(item.getId(), item);
                            loaded++;
                        } else {
                            skipped++;
                        }
                    } catch (Exception e) {
                        CandyCoinsMod.LOGGER.warn("[CandyShop] Skipping invalid exchange entry: {}", e.getMessage());
                        skipped++;
                    }
                }
            }

            CandyCoinsMod.LOGGER.info("[CandyShop] Synced {} items from JSON config ({} skipped)", loaded, skipped);
            return loaded > 0;
        } catch (Exception e) {
            CandyCoinsMod.LOGGER.error("[CandyShop] Failed to parse JSON config: {}", e.getMessage());
            return false;
        }
    }

    public static boolean loadFromConfig(List<ShopItem> items, Map<String, ShopItem> byId) {
        if (configDir == null) {
            CandyCoinsMod.LOGGER.warn("[CandyShop] Config dir not set, using hardcoded defaults");
            loadDefaults(items, byId);
            return false;
        }

        Path configFile = configDir.resolve(CONFIG_FILE);

        if (!Files.exists(configFile)) {
            CandyCoinsMod.LOGGER.info("[CandyShop] Config file not found, generating default: {}", configFile);
            loadDefaults(items, byId);
            saveConfig(configFile, items);
            return false;
        }

        try {
            String json = Files.readString(configFile, StandardCharsets.UTF_8);
            boolean ok = loadFromJsonString(json, items, byId);

            if (!ok || items.isEmpty()) {
                CandyCoinsMod.LOGGER.warn("[CandyShop] No items loaded from config! Falling back to defaults.");
                items.clear();
                byId.clear();
                loadDefaults(items, byId);
                return false;
            }

            return true;
        } catch (Exception e) {
            CandyCoinsMod.LOGGER.error("[CandyShop] Failed to load config from {}: {}. Using defaults.", configFile, e.getMessage());
            loadDefaults(items, byId);
            return false;
        }
    }

    private static ShopItem parseItem(JsonObject obj) {
        String id = obj.get("id").getAsString();
        String itemId = obj.get("itemId").getAsString();
        ShopCategory category = ShopCategory.valueOf(obj.get("category").getAsString().toUpperCase());
        int count = obj.has("count") ? obj.get("count").getAsInt() : 1;
        CoinItem.Type buyCoin = CoinItem.Type.valueOf(obj.get("buyCoin").getAsString().toUpperCase());
        int buyCost = obj.get("buyCost").getAsInt();
        CoinItem.Type sellCoin = obj.has("sellCoin") ? CoinItem.Type.valueOf(obj.get("sellCoin").getAsString().toUpperCase()) : CoinItem.Type.IRON;
        int sellEarn = obj.has("sellEarn") ? obj.get("sellEarn").getAsInt() : 0;

        if (id == null || id.isEmpty() || itemId == null || itemId.isEmpty()) {
            return null;
        }

        return new ShopItem(id, itemId, category, count, buyCoin, buyCost, sellCoin, sellEarn);
    }

    private static ShopItem parseExchange(JsonObject obj) {
        String id = obj.get("id").getAsString();
        CoinItem.Type inCoin = CoinItem.Type.valueOf(obj.get("inCoin").getAsString().toUpperCase());
        int inCount = obj.get("inCount").getAsInt();
        CoinItem.Type outCoin = CoinItem.Type.valueOf(obj.get("outCoin").getAsString().toUpperCase());
        int outCount = obj.get("outCount").getAsInt();

        if (id == null || id.isEmpty()) {
            return null;
        }

        return new ShopItem(id, ShopCategory.EXCHANGE, inCoin, inCount, outCoin, outCount);
    }

    public static void saveConfig(Path configFile, List<ShopItem> items) {
        try {
            JsonObject root = new JsonObject();
            JsonArray itemsArr = new JsonArray();
            JsonArray exchangesArr = new JsonArray();

            for (ShopItem it : items) {
                if (it.isExchange()) {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("id", it.getId());
                    obj.addProperty("inCoin", it.getExchangeInCoin().name());
                    obj.addProperty("inCount", it.getExchangeInCount());
                    obj.addProperty("outCoin", it.getExchangeOutCoin().name());
                    obj.addProperty("outCount", it.getExchangeOutCount());
                    exchangesArr.add(obj);
                } else {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("id", it.getId());
                    obj.addProperty("itemId", it.getItemId());
                    obj.addProperty("category", it.getCategory().name());
                    obj.addProperty("count", it.getCount());
                    obj.addProperty("buyCoin", it.getBuyCoin().name());
                    obj.addProperty("buyCost", it.getBuyCost());
                    obj.addProperty("sellCoin", it.getSellCoin().name());
                    obj.addProperty("sellEarn", it.getSellEarn());
                    itemsArr.add(obj);
                }
            }

            root.add("items", itemsArr);
            root.add("exchanges", exchangesArr);

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            String json = gson.toJson(root);
            rawJsonCache = json;

            Files.createDirectories(configFile.getParent());
            Files.writeString(configFile, json, StandardCharsets.UTF_8);
            CandyCoinsMod.LOGGER.info("[CandyShop] Config saved to {}", configFile);
        } catch (IOException e) {
            CandyCoinsMod.LOGGER.error("[CandyShop] Failed to save config: {}", e.getMessage());
        }
    }

    /**
     * Hardcoded fallback defaults with all ~90 items.
     * Used only when config file does not exist or fails to load.
     */
    public static void loadDefaults(List<ShopItem> items, Map<String, ShopItem> byId) {
        items.clear();
        byId.clear();

        reg(items, byId, "ammo_9mm", "pointblank:ammo9mm", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 4);
        reg(items, byId, "ammo_45acp", "pointblank:ammo45acp", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 4);
        reg(items, byId, "ammo_12gauge", "pointblank:ammo12gauge", ShopCategory.AMMO, 12, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 7);
        reg(items, byId, "ammo_545", "pointblank:ammo545", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "ammo_556", "pointblank:ammo556", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "ammo_762", "pointblank:ammo762", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "ammo_762x51", "pointblank:ammo762x51", ShopCategory.AMMO, 12, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "ammo_338lapua", "pointblank:ammo338lapua", ShopCategory.AMMO, 6, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);
        reg(items, byId, "ammo_50bmg", "pointblank:ammo50bmg", ShopCategory.AMMO, 4, CoinItem.Type.SILVER, 6, CoinItem.Type.SILVER, 2);
        reg(items, byId, "ammo_57", "pointblank:ammo57", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "ammo_68", "pointblank:ammo68", ShopCategory.AMMO, 16, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "grenade", "pointblank:grenade", ShopCategory.AMMO, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "grenade40mm", "pointblank:grenade40mm", ShopCategory.AMMO, 2, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);

        reg(items, byId, "gun_m9", "pointblank:m9", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 7);
        reg(items, byId, "gun_m1911a1", "pointblank:m1911a1", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 7);
        reg(items, byId, "gun_glock17", "pointblank:glock17", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "gun_p30l", "pointblank:p30l", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "gun_m870", "pointblank:m870", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "gun_m590", "pointblank:m590", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "gun_spas12", "pointblank:spas12", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 6, CoinItem.Type.SILVER, 2);
        reg(items, byId, "gun_mp5", "pointblank:mp5", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);
        reg(items, byId, "gun_ump45", "pointblank:ump45", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);
        reg(items, byId, "gun_vector", "pointblank:vector", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 8, CoinItem.Type.SILVER, 3);
        reg(items, byId, "gun_ak74", "pointblank:ak74", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 8, CoinItem.Type.SILVER, 3);
        reg(items, byId, "gun_ak47", "pointblank:ak47", ShopCategory.WEAPONS, 1, CoinItem.Type.SILVER, 8, CoinItem.Type.SILVER, 3);
        reg(items, byId, "gun_m4a1", "pointblank:m4a1", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 4);
        reg(items, byId, "gun_aug", "pointblank:aug", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 4);
        reg(items, byId, "gun_g36c", "pointblank:g36c", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 4);
        reg(items, byId, "gun_hk416", "pointblank:hk416", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 5);
        reg(items, byId, "gun_scarl", "pointblank:scarl", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 5);
        reg(items, byId, "gun_mk14ebr", "pointblank:mk14ebr", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 6);
        reg(items, byId, "gun_l96a1", "pointblank:l96a1", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 2, CoinItem.Type.SILVER, 8);
        reg(items, byId, "gun_m249", "pointblank:m249", ShopCategory.WEAPONS, 1, CoinItem.Type.GOLD, 2, CoinItem.Type.GOLD, 1);

        reg(items, byId, "att_aimpoint", "pointblank:aimpoint", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "att_holographic", "pointblank:holographic", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "att_acog", "pointblank:acog", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);
        reg(items, byId, "att_specter", "pointblank:specter", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);
        reg(items, byId, "att_precision_scope", "pointblank:precision_scope", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 8, CoinItem.Type.SILVER, 3);
        reg(items, byId, "att_foregrip", "pointblank:foregrip", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "att_ar_suppressor", "pointblank:ar_suppressor", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "att_ak_suppressor", "pointblank:ak_suppressor", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "att_smg_suppressor", "pointblank:smg_suppressor", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "att_sg_suppressor", "pointblank:sg_suppressor", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "part_gunmetal_ingot", "pointblank:gunmetal_ingot", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "part_guninternals", "pointblank:guninternals", ShopCategory.ATTACHMENTS, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);

        reg(items, byId, "med_bandage", "candy_medicine:bandage", ShopCategory.MEDICAL, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "med_morphine", "candy_medicine:morphine", ShopCategory.MEDICAL, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "med_thermometer", "toughasnails:thermometer", ShopCategory.MEDICAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);

        reg(items, byId, "food_bread", "minecraft:bread", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 2, CoinItem.Type.IRON, 1);
        reg(items, byId, "food_apple", "minecraft:apple", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 2, CoinItem.Type.IRON, 1);
        reg(items, byId, "food_carrot", "minecraft:carrot", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 2, CoinItem.Type.IRON, 1);
        reg(items, byId, "food_baked_potato", "minecraft:baked_potato", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 2, CoinItem.Type.IRON, 1);
        reg(items, byId, "food_cooked_beef", "minecraft:cooked_beef", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "food_cooked_porkchop", "minecraft:cooked_porkchop", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "food_golden_carrot", "minecraft:golden_carrot", ShopCategory.FOOD, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 4);
        reg(items, byId, "food_glistering_melon", "minecraft:glistering_melon_slice", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 4, CoinItem.Type.IRON, 1);
        reg(items, byId, "drink_purified_water", "toughasnails:purified_water_bottle", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "drink_apple_juice", "toughasnails:apple_juice", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "drink_melon_juice", "toughasnails:melon_juice", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "drink_berry_juice", "toughasnails:sweet_berry_juice", ShopCategory.FOOD, 1, CoinItem.Type.IRON, 3, CoinItem.Type.IRON, 1);
        reg(items, byId, "drink_leather_canteen", "toughasnails:leather_purified_water_canteen", ShopCategory.FOOD, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 4);
        reg(items, byId, "drink_iron_canteen", "toughasnails:iron_purified_water_canteen", ShopCategory.FOOD, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "tool_water_purifier", "toughasnails:water_purifier", ShopCategory.FOOD, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "tool_rain_collector", "toughasnails:rain_collector", ShopCategory.FOOD, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);

        reg(items, byId, "backpack_small", "backpack:small_backpack", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 8);
        reg(items, byId, "backpack_medium", "backpack:medium_backpack", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 2);
        reg(items, byId, "backpack_large", "backpack:large_backpack", ShopCategory.SURVIVAL, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 4);

        reg(items, byId, "armor_leather_helmet", "minecraft:leather_helmet", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);
        reg(items, byId, "armor_leather_chestplate", "minecraft:leather_chestplate", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 5);
        reg(items, byId, "armor_leather_leggings", "minecraft:leather_leggings", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 4);
        reg(items, byId, "armor_leather_boots", "minecraft:leather_boots", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);

        reg(items, byId, "armor_wool_helmet", "toughasnails:wool_helmet", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 6);
        reg(items, byId, "armor_wool_chestplate", "toughasnails:wool_chestplate", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);

        reg(items, byId, "armor_chainmail_helmet", "minecraft:chainmail_helmet", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "armor_chainmail_chestplate", "minecraft:chainmail_chestplate", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "armor_chainmail_leggings", "minecraft:chainmail_leggings", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);

        reg(items, byId, "armor_iron_helmet", "minecraft:iron_helmet", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);
        reg(items, byId, "armor_iron_chestplate", "minecraft:iron_chestplate", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 6, CoinItem.Type.SILVER, 2);
        reg(items, byId, "armor_iron_leggings", "minecraft:iron_leggings", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 5, CoinItem.Type.SILVER, 1);
        reg(items, byId, "armor_iron_boots", "minecraft:iron_boots", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 4, CoinItem.Type.SILVER, 1);

        reg(items, byId, "armor_diamond_helmet", "minecraft:diamond_helmet", ShopCategory.SURVIVAL, 1, CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 4);
        reg(items, byId, "armor_diamond_chestplate", "minecraft:diamond_chestplate", ShopCategory.SURVIVAL, 1, CoinItem.Type.GOLD, 2, CoinItem.Type.SILVER, 6);

        reg(items, byId, "tool_compass", "minecraft:compass", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);
        reg(items, byId, "tool_flint_and_steel", "minecraft:flint_and_steel", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);
        reg(items, byId, "tool_shears", "minecraft:shears", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);
        reg(items, byId, "tool_torch", "minecraft:torch", ShopCategory.SURVIVAL, 8, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 2);
        reg(items, byId, "tool_stone_axe", "minecraft:stone_axe", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);
        reg(items, byId, "tool_iron_axe", "minecraft:iron_axe", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 6);
        reg(items, byId, "tool_iron_pickaxe", "minecraft:iron_pickaxe", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 2, CoinItem.Type.IRON, 6);
        reg(items, byId, "tool_iron_shovel", "minecraft:iron_shovel", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 4);
        reg(items, byId, "mat_coal", "minecraft:coal", ShopCategory.SURVIVAL, 4, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 2);
        reg(items, byId, "mat_iron_ingot", "minecraft:iron_ingot", ShopCategory.SURVIVAL, 2, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 5);
        reg(items, byId, "mat_chain", "minecraft:chain", ShopCategory.SURVIVAL, 2, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 5);

        reg(items, byId, "car_canister_empty", "candy_car:empty_canister", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 3);
        reg(items, byId, "car_canister_fuel", "candy_car:fuel_canister", ShopCategory.SURVIVAL, 1, CoinItem.Type.SILVER, 3, CoinItem.Type.SILVER, 1);
        reg(items, byId, "car_pickup", "candy_car:car_pickup", ShopCategory.SURVIVAL, 1, CoinItem.Type.GOLD, 3, CoinItem.Type.GOLD, 1);

        regEx(items, byId, "ex_iron_to_silver", CoinItem.Type.IRON, 10, CoinItem.Type.SILVER, 1);
        regEx(items, byId, "ex_silver_to_gold", CoinItem.Type.SILVER, 10, CoinItem.Type.GOLD, 1);
        regEx(items, byId, "ex_gold_to_silver", CoinItem.Type.GOLD, 1, CoinItem.Type.SILVER, 10);
        regEx(items, byId, "ex_silver_to_iron", CoinItem.Type.SILVER, 1, CoinItem.Type.IRON, 10);
    }

    private static void reg(List<ShopItem> items, Map<String, ShopItem> byId,
                            String id, String itemId, ShopCategory cat, int count,
                            CoinItem.Type buyCoin, int buyCost, CoinItem.Type sellCoin, int sellEarn) {
        ShopItem item = new ShopItem(id, itemId, cat, count, buyCoin, buyCost, sellCoin, sellEarn);
        items.add(item);
        byId.put(id, item);
    }

    private static void regEx(List<ShopItem> items, Map<String, ShopItem> byId,
                              String id, CoinItem.Type inCoin, int inCount, CoinItem.Type outCoin, int outCount) {
        ShopItem item = new ShopItem(id, ShopCategory.EXCHANGE, inCoin, inCount, outCoin, outCount);
        items.add(item);
        byId.put(id, item);
    }
}
