package com.adminlootspawner.data;

import java.util.ArrayList;
import java.util.List;

public class LootProfile {

    private String id;
    private String displayName;
    private int color; // RGB hex, e.g. 0xFF4444
    private long cycleIntervalSeconds;
    private double offsetY;
    private int minRolls;
    private int maxRolls;
    private List<LootEntry> entries;
    private String vanillaLootTableId; // If set, generates from vanilla LootTable instead

    public LootProfile() {
        this.entries = new ArrayList<>();
    }

    public LootProfile(String id, String displayName, int color, long cycleIntervalSeconds, double offsetY, int minRolls, int maxRolls, List<LootEntry> entries, String vanillaLootTableId) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.cycleIntervalSeconds = cycleIntervalSeconds;
        this.offsetY = offsetY;
        this.minRolls = minRolls;
        this.maxRolls = maxRolls;
        this.entries = entries != null ? entries : new ArrayList<>();
        this.vanillaLootTableId = vanillaLootTableId != null ? vanillaLootTableId : "";
    }

    public String getId() {
        return id != null ? id : "default";
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDisplayName() {
        return displayName != null ? displayName : getId();
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getColor() {
        return color != 0 ? color : 0x33CCFF;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public long getCycleIntervalSeconds() {
        return Math.max(1, cycleIntervalSeconds);
    }

    public void setCycleIntervalSeconds(long cycleIntervalSeconds) {
        this.cycleIntervalSeconds = cycleIntervalSeconds;
    }

    public double getOffsetY() {
        return offsetY;
    }

    public void setOffsetY(double offsetY) {
        this.offsetY = offsetY;
    }

    public int getMinRolls() {
        return Math.max(0, minRolls);
    }

    public void setMinRolls(int minRolls) {
        this.minRolls = minRolls;
    }

    public int getMaxRolls() {
        return Math.max(getMinRolls(), maxRolls);
    }

    public void setMaxRolls(int maxRolls) {
        this.maxRolls = maxRolls;
    }

    public List<LootEntry> getEntries() {
        if (entries == null) entries = new ArrayList<>();
        return entries;
    }

    public void setEntries(List<LootEntry> entries) {
        this.entries = entries;
    }

    public String getVanillaLootTableId() {
        return vanillaLootTableId != null ? vanillaLootTableId : "";
    }

    public void setVanillaLootTableId(String vanillaLootTableId) {
        this.vanillaLootTableId = vanillaLootTableId;
    }

    public boolean isVanilla() {
        return vanillaLootTableId != null && !vanillaLootTableId.trim().isEmpty();
    }
}
