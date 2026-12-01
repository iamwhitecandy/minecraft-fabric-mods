package com.dayz.zombies.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ZombieProfileConfig {
    public Integer maxZombies = null;
    public Integer respawnCooldownSeconds = null;
    public Double spawnChance = null;
    public Double health = null;
    public Double movementSpeed = null;
    public Double attackDamage = null;
    public Double followRange = null;
    public Double knockbackResistance = null;

    public String helmet = null;
    public String chestplate = null;
    public String leggings = null;
    public String boots = null;
    public String mainHand = null;
    public String offHand = null;

    public Float equipmentDropChance = null;
    public Double runnerChance = null;
    public Double babyChance = null;
    public Integer xpDrop = null;
    public Boolean disableExperienceDrop = null;

    public Double fovDegrees = null;
    public Double visualRange = null;
    public Double sprintVisualRange = null;
    public Double sneakVisualRange = null;
    public Double crawlVisualRange = null;
    public Double crawlNoiseRadius = null;
    public Double sneakNoiseRadius = null;
    public Double walkNoiseRadius = null;
    public Double sprintNoiseRadius = null;
    public Double gunshotNoiseRadius = null;
    public Double gunshotGuaranteedRadius = null;
    public Double gunshotReactionChance = null;
    public Boolean gunshotDistanceFalloff = null;
    public Integer lostVisualTimeoutTicks = null;
    public Double packAlertRadius = null;

    public List<DropConfig> customDrops = null;

    public ZombieProfileConfig() {}

    private ZombieProfileConfig getDefaultProfile(DayZZombiesConfig global) {
        if (global != null && global.profiles != null) {
            ZombieProfileConfig def = global.profiles.get("_default");
            if (def != null && def != this) {
                return def;
            }
            def = global.profiles.get("default");
            if (def != null && def != this) {
                return def;
            }
        }
        return null;
    }

    public int getMaxZombies(DayZZombiesConfig global) {
        if (this.maxZombies != null) return this.maxZombies;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.maxZombies != null) return def.maxZombies;
        return 2;
    }

    public int getRespawnCooldownSeconds(DayZZombiesConfig global) {
        if (this.respawnCooldownSeconds != null && this.respawnCooldownSeconds > 0) return this.respawnCooldownSeconds;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.respawnCooldownSeconds != null && def.respawnCooldownSeconds > 0) return def.respawnCooldownSeconds;
        return global != null ? global.respawnCooldownSeconds : 120;
    }

    public double getSpawnChance(DayZZombiesConfig global) {
        if (this.spawnChance != null) return this.spawnChance;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.spawnChance != null) return def.spawnChance;
        return 1.0;
    }

    public double getHealth(DayZZombiesConfig global) {
        if (this.health != null) return this.health;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.health != null) return def.health;
        return 20.0;
    }

    public double getMovementSpeed(DayZZombiesConfig global) {
        if (this.movementSpeed != null) return this.movementSpeed;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.movementSpeed != null) return def.movementSpeed;
        return 0.23;
    }

    public double getAttackDamage(DayZZombiesConfig global) {
        if (this.attackDamage != null) return this.attackDamage;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.attackDamage != null) return def.attackDamage;
        return 4.0;
    }

    public double getFollowRange(DayZZombiesConfig global) {
        if (this.followRange != null) return this.followRange;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.followRange != null) return def.followRange;
        return 36.0;
    }

    public double getKnockbackResistance(DayZZombiesConfig global) {
        if (this.knockbackResistance != null) return this.knockbackResistance;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.knockbackResistance != null) return def.knockbackResistance;
        return 0.0;
    }

    public float getEquipmentDropChance(DayZZombiesConfig global) {
        if (this.equipmentDropChance != null) return this.equipmentDropChance;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.equipmentDropChance != null) return def.equipmentDropChance;
        return 0.05f;
    }

    public double getRunnerChance(DayZZombiesConfig global) {
        if (this.runnerChance != null) return this.runnerChance;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.runnerChance != null) return def.runnerChance;
        return 0.25;
    }

    public double getBabyChance(DayZZombiesConfig global) {
        if (this.babyChance != null) return this.babyChance;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.babyChance != null) return def.babyChance;
        return 0.0;
    }

    public int getXpDrop(DayZZombiesConfig global) {
        if (this.xpDrop != null && this.xpDrop >= 0) return this.xpDrop;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.xpDrop != null && def.xpDrop >= 0) return def.xpDrop;
        return -1;
    }

    public boolean isDisableExperienceDrop(DayZZombiesConfig global) {
        if (this.disableExperienceDrop != null) return this.disableExperienceDrop;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.disableExperienceDrop != null) return def.disableExperienceDrop;
        return global != null ? global.disableExperienceDrop : true;
    }

    public double getFovDegrees(DayZZombiesConfig global) {
        if (this.fovDegrees != null) return this.fovDegrees;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.fovDegrees != null) return def.fovDegrees;
        return global != null ? global.fovDegrees : 130.0;
    }

    public double getVisualRange(DayZZombiesConfig global) {
        if (this.visualRange != null) return this.visualRange;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.visualRange != null) return def.visualRange;
        return global != null ? global.visualRange : 28.0;
    }

    public double getSprintVisualRange(DayZZombiesConfig global) {
        if (this.sprintVisualRange != null) return this.sprintVisualRange;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.sprintVisualRange != null) return def.sprintVisualRange;
        return global != null ? global.sprintVisualRange : 34.0;
    }

    public double getSneakVisualRange(DayZZombiesConfig global) {
        if (this.sneakVisualRange != null) return this.sneakVisualRange;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.sneakVisualRange != null) return def.sneakVisualRange;
        return global != null ? global.sneakVisualRange : 14.0;
    }

    public double getCrawlVisualRange(DayZZombiesConfig global) {
        if (this.crawlVisualRange != null && this.crawlVisualRange >= 0.0) return this.crawlVisualRange;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.crawlVisualRange != null && def.crawlVisualRange >= 0.0) return def.crawlVisualRange;
        return global != null ? global.crawlVisualRange : 8.0;
    }

    public double getCrawlNoiseRadius(DayZZombiesConfig global) {
        if (this.crawlNoiseRadius != null && this.crawlNoiseRadius >= 0.0) return this.crawlNoiseRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.crawlNoiseRadius != null && def.crawlNoiseRadius >= 0.0) return def.crawlNoiseRadius;
        return global != null ? global.crawlNoiseRadius : 1.5;
    }

    public double getSneakNoiseRadius(DayZZombiesConfig global) {
        if (this.sneakNoiseRadius != null) return this.sneakNoiseRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.sneakNoiseRadius != null) return def.sneakNoiseRadius;
        return global != null ? global.sneakNoiseRadius : 3.5;
    }

    public double getWalkNoiseRadius(DayZZombiesConfig global) {
        if (this.walkNoiseRadius != null) return this.walkNoiseRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.walkNoiseRadius != null) return def.walkNoiseRadius;
        return global != null ? global.walkNoiseRadius : 8.5;
    }

    public double getSprintNoiseRadius(DayZZombiesConfig global) {
        if (this.sprintNoiseRadius != null) return this.sprintNoiseRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.sprintNoiseRadius != null) return def.sprintNoiseRadius;
        return global != null ? global.sprintNoiseRadius : 18.0;
    }

    public double getGunshotNoiseRadius(DayZZombiesConfig global) {
        if (this.gunshotNoiseRadius != null) return this.gunshotNoiseRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.gunshotNoiseRadius != null) return def.gunshotNoiseRadius;
        return global != null ? global.gunshotNoiseRadius : 55.0;
    }

    public double getGunshotGuaranteedRadius(DayZZombiesConfig global) {
        if (this.gunshotGuaranteedRadius != null) return this.gunshotGuaranteedRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.gunshotGuaranteedRadius != null) return def.gunshotGuaranteedRadius;
        return global != null ? global.gunshotGuaranteedRadius : 16.0;
    }

    public double getGunshotReactionChance(DayZZombiesConfig global) {
        if (this.gunshotReactionChance != null && this.gunshotReactionChance >= 0.0) return this.gunshotReactionChance;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.gunshotReactionChance != null && def.gunshotReactionChance >= 0.0) return def.gunshotReactionChance;
        return global != null ? global.gunshotReactionChance : 0.85;
    }

    public boolean isGunshotDistanceFalloff(DayZZombiesConfig global) {
        if (this.gunshotDistanceFalloff != null) return this.gunshotDistanceFalloff;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.gunshotDistanceFalloff != null) return def.gunshotDistanceFalloff;
        return global != null ? global.gunshotDistanceFalloff : true;
    }

    public int getLostVisualTimeoutTicks(DayZZombiesConfig global) {
        if (this.lostVisualTimeoutTicks != null) return this.lostVisualTimeoutTicks;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.lostVisualTimeoutTicks != null) return def.lostVisualTimeoutTicks;
        return global != null ? global.lostVisualTimeoutTicks : 100;
    }

    public double getPackAlertRadius(DayZZombiesConfig global) {
        if (this.packAlertRadius != null) return this.packAlertRadius;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.packAlertRadius != null) return def.packAlertRadius;
        return global != null ? global.packAlertRadius : 10.0;
    }

    public String getHelmet() { return helmet != null ? helmet : ""; }
    public String getChestplate() { return chestplate != null ? chestplate : ""; }
    public String getLeggings() { return leggings != null ? leggings : ""; }
    public String getBoots() { return boots != null ? boots : ""; }
    public String getMainHand() { return mainHand != null ? mainHand : ""; }
    public String getOffHand() { return offHand != null ? offHand : ""; }

    public List<DropConfig> getCustomDrops(DayZZombiesConfig global) {
        if (this.customDrops != null) return this.customDrops;
        ZombieProfileConfig def = getDefaultProfile(global);
        if (def != null && def.customDrops != null) return def.customDrops;
        return Collections.emptyList();
    }

    public void addCustomDrop(DropConfig drop) {
        if (this.customDrops == null) {
            this.customDrops = new ArrayList<>();
        }
        this.customDrops.add(drop);
    }

    public static ZombieProfileConfig createDefaultProfile() {
        ZombieProfileConfig def = new ZombieProfileConfig();
        def.maxZombies = 2;
        def.respawnCooldownSeconds = 120;
        def.spawnChance = 1.0;
        def.health = 20.0;
        def.movementSpeed = 0.23;
        def.attackDamage = 4.5;
        def.followRange = 36.0;
        def.knockbackResistance = 0.0;
        def.equipmentDropChance = 0.05f;
        def.runnerChance = 0.25;
        def.babyChance = 0.0;
        def.xpDrop = -1;
        def.disableExperienceDrop = true;
        def.fovDegrees = 130.0;
        def.visualRange = 28.0;
        def.sprintVisualRange = 34.0;
        def.sneakVisualRange = 14.0;
        def.crawlVisualRange = 8.0;
        def.crawlNoiseRadius = 1.5;
        def.sneakNoiseRadius = 3.5;
        def.walkNoiseRadius = 8.5;
        def.sprintNoiseRadius = 18.0;
        def.gunshotNoiseRadius = 55.0;
        def.gunshotGuaranteedRadius = 16.0;
        def.gunshotReactionChance = 0.85;
        def.gunshotDistanceFalloff = true;
        def.lostVisualTimeoutTicks = 100;
        def.packAlertRadius = 10.0;
        def.chestplate = "minecraft:leather_chestplate:#556B2F";
        def.customDrops = new ArrayList<>();
        def.customDrops.add(new DropConfig("minecraft:bread", 1, 1, 0.25));
        return def;
    }
}
