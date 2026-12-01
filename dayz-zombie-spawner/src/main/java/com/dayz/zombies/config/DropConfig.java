package com.dayz.zombies.config;

public class DropConfig {
    public String itemId = "minecraft:bread";
    public int minCount = 1;
    public int maxCount = 1;
    public double chance = 0.2;

    public DropConfig() {}

    public DropConfig(String itemId, int minCount, int maxCount, double chance) {
        this.itemId = itemId;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.chance = chance;
    }
}
