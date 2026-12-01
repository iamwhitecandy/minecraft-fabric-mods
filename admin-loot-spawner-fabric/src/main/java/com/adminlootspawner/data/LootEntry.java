package com.adminlootspawner.data;

public class LootEntry {

    private String itemId;
    private int weight;
    private int minCount;
    private int maxCount;
    private String itemJson; // Serialized ItemStack with full enchantments and components
    private String customDisplayName; // Display label for GUI

    public LootEntry() {
        this.itemId = "minecraft:apple";
        this.weight = 10;
        this.minCount = 1;
        this.maxCount = 1;
        this.itemJson = "";
        this.customDisplayName = "";
    }

    public LootEntry(String itemId, int weight, int minCount, int maxCount) {
        this.itemId = itemId;
        this.weight = weight;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.itemJson = "";
        this.customDisplayName = "";
    }

    public LootEntry(String itemId, int weight, int minCount, int maxCount, String itemJson, String customDisplayName) {
        this.itemId = itemId;
        this.weight = weight;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.itemJson = itemJson != null ? itemJson : "";
        this.customDisplayName = customDisplayName != null ? customDisplayName : "";
    }

    public String getItemId() {
        return itemId != null ? itemId : "minecraft:apple";
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public int getWeight() {
        return Math.max(1, weight);
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public int getMinCount() {
        return Math.max(1, minCount);
    }

    public void setMinCount(int minCount) {
        this.minCount = minCount;
    }

    public int getMaxCount() {
        return Math.max(getMinCount(), maxCount);
    }

    public void setMaxCount(int maxCount) {
        this.maxCount = maxCount;
    }

    public String getItemJson() {
        return itemJson != null ? itemJson : "";
    }

    public void setItemJson(String itemJson) {
        this.itemJson = itemJson;
    }

    public String getCustomDisplayName() {
        return customDisplayName != null ? customDisplayName : "";
    }

    public void setCustomDisplayName(String customDisplayName) {
        this.customDisplayName = customDisplayName;
    }

    public boolean hasCustomData() {
        return itemJson != null && !itemJson.trim().isEmpty();
    }

    public boolean isEmptyOrAir() {
        if (itemId == null || itemId.isEmpty()) return true;
        String lower = itemId.toLowerCase();
        return lower.equals("minecraft:air") || lower.equals("air") || lower.equals("empty") || lower.equals("none") || lower.equals("пустота") || lower.equals("ничего");
    }
}
