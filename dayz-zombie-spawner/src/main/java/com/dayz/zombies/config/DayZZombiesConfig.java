package com.dayz.zombies.config;

import java.util.HashMap;
import java.util.Map;

public class DayZZombiesConfig {
    public boolean enabled = true;
    public boolean disableNaturalWildernessZombies = true;
    public boolean allowBabyZombies = false;
    public boolean disableExperienceDrop = true; // Completely disables XP orbs dropping from DayZ zombies
    public int checkIntervalTicks = 100;
    public int respawnCooldownSeconds = 120;
    public double playerActivationDistance = 48.0;
    public double minSpawnRadius = 6.0;
    public double maxSpawnRadius = 24.0;
    public double minPlayerDistance = 12.0; // Guaranteed safety buffer around all players (never spawn closer than this)
    public double spawnerLeashRadius = 28.0; // Radius beyond which a wandering/chasing zombie puts its spawner on cooldown
    public int maxElevationDifference = 2; // Max 2 blocks up/down from spawner floor! Rejects roofs and mountains!
    public double despawnDistance = 64.0;
    public int globalZombieCap = 120;
    public int areaZombieDensityCap = 12; // Max DayZ zombies within 30 blocks of spawner

    public double fovDegrees = 130.0; // Vision cone angle in front of zombie
    public double visualRange = 28.0; // Distance a zombie can see a standing/walking player in daylight
    public double sprintVisualRange = 34.0; // Distance a zombie spots a sprinting player in FOV
    public double sneakVisualRange = 14.0; // Distance a zombie spots a crouching player in FOV
    public double crawlVisualRange = 8.0; // Distance a zombie spots a crawling / prone player in FOV
    public double crawlNoiseRadius = 1.5; // Crawling player noise hearing radius
    public double sneakNoiseRadius = 3.5; // Sneaking player footstep hearing radius
    public double walkNoiseRadius = 8.5; // Walking player footstep hearing radius
    public double sprintNoiseRadius = 18.0; // Sprinting player footstep hearing radius
    public double gunshotNoiseRadius = 55.0; // Gunfire / explosion hearing and investigation radius
    public double gunshotGuaranteedRadius = 16.0; // Guaranteed reaction radius (zombies within this distance ALWAYS 100% investigate)
    public double gunshotReactionChance = 0.85; // Base reaction chance at distance
    public boolean gunshotDistanceFalloff = true; // Scale reaction chance down as distance increases (farther = lower chance)
    public int lostVisualTimeoutTicks = 100;
    public double packAlertRadius = 10.0; // Radius to alert nearby pack members on attack

    public Map<String, ZombieProfileConfig> profiles = new HashMap<>();

    public static DayZZombiesConfig createDefault() {
        DayZZombiesConfig config = new DayZZombiesConfig();

        ZombieProfileConfig t1 = new ZombieProfileConfig();
        t1.maxZombies = 2;
        t1.respawnCooldownSeconds = 60;
        t1.health = 20.0;
        t1.movementSpeed = 0.23;
        t1.attackDamage = 4.0;
        t1.followRange = 32.0;
        t1.chestplate = "minecraft:leather_chestplate:#46698C";
        t1.addCustomDrop(new DropConfig("minecraft:bread", 1, 2, 0.35));
        t1.addCustomDrop(new DropConfig("minecraft:apple", 1, 1, 0.25));
        config.profiles.put("Tier_1", t1);

        ZombieProfileConfig t2 = new ZombieProfileConfig();
        t2.maxZombies = 2;
        t2.respawnCooldownSeconds = 120;
        t2.health = 22.0;
        t2.movementSpeed = 0.24;
        t2.attackDamage = 5.0;
        t2.followRange = 36.0;
        t2.chestplate = "minecraft:leather_chestplate:#604735";
        t2.leggings = "minecraft:leather_leggings:#2A2D34";
        t2.runnerChance = 0.30;
        t2.addCustomDrop(new DropConfig("minecraft:cooked_beef", 1, 2, 0.30));
        t2.addCustomDrop(new DropConfig("minecraft:iron_nugget", 1, 3, 0.25));
        config.profiles.put("Tier_2", t2);

        ZombieProfileConfig t3 = new ZombieProfileConfig();
        t3.maxZombies = 3;
        t3.respawnCooldownSeconds = 180;
        t3.health = 25.0;
        t3.movementSpeed = 0.25;
        t3.attackDamage = 7.0; // Compensated bare-hand damage (was iron sword)
        t3.followRange = 40.0;
        t3.helmet = "minecraft:chainmail_helmet";
        t3.chestplate = "minecraft:leather_chestplate:#1C2A39";
        t3.leggings = "minecraft:leather_leggings:#1C2A39";
        t3.boots = "minecraft:iron_boots";
        t3.mainHand = ""; // Bare hands
        t3.equipmentDropChance = 0.08f;
        t3.addCustomDrop(new DropConfig("minecraft:arrow", 2, 6, 0.40));
        t3.addCustomDrop(new DropConfig("minecraft:iron_ingot", 1, 1, 0.20));
        config.profiles.put("Tier_3", t3);

        ZombieProfileConfig t4 = new ZombieProfileConfig();
        t4.maxZombies = 3;
        t4.respawnCooldownSeconds = 300;
        t4.health = 30.0;
        t4.movementSpeed = 0.27;
        t4.attackDamage = 9.0; // Lethal military bare-hand damage (was iron sword)
        t4.followRange = 44.0;
        t4.knockbackResistance = 0.2;
        t4.helmet = "minecraft:iron_helmet";
        t4.chestplate = "minecraft:iron_chestplate";
        t4.leggings = "minecraft:chainmail_leggings";
        t4.boots = "minecraft:iron_boots";
        t4.mainHand = ""; // Bare hands
        t4.runnerChance = 0.40;
        t4.equipmentDropChance = 0.12f;
        t4.addCustomDrop(new DropConfig("minecraft:gunpowder", 1, 3, 0.50));
        t4.addCustomDrop(new DropConfig("minecraft:iron_ingot", 1, 2, 0.35));
        t4.addCustomDrop(new DropConfig("minecraft:golden_apple", 1, 1, 0.08));
        config.profiles.put("Tier_4", t4);

        ZombieProfileConfig med = new ZombieProfileConfig();
        med.maxZombies = 2;
        med.respawnCooldownSeconds = 180;
        med.health = 20.0;
        med.movementSpeed = 0.23;
        med.attackDamage = 5.0;
        med.followRange = 32.0;
        med.chestplate = "minecraft:leather_chestplate:#EAEAEA";
        med.leggings = "minecraft:leather_leggings:#EAEAEA";
        med.mainHand = ""; // Bare hands (was shears)
        med.addCustomDrop(new DropConfig("minecraft:potion", 1, 1, 0.30));
        med.addCustomDrop(new DropConfig("minecraft:golden_carrot", 1, 2, 0.30));
        config.profiles.put("Medical", med);
        config.profiles.put("medical", med);

        ZombieProfileConfig ind = new ZombieProfileConfig();
        ind.maxZombies = 2;
        ind.respawnCooldownSeconds = 150;
        ind.health = 26.0;
        ind.movementSpeed = 0.21;
        ind.attackDamage = 7.0; // Heavy builder punches (was iron pickaxe)
        ind.followRange = 35.0;
        ind.knockbackResistance = 0.4;
        ind.helmet = "minecraft:leather_helmet:#FFA500";
        ind.boots = "minecraft:iron_boots";
        ind.mainHand = ""; // Bare hands (was iron pickaxe)
        ind.addCustomDrop(new DropConfig("minecraft:iron_ingot", 1, 2, 0.35));
        ind.addCustomDrop(new DropConfig("minecraft:coal", 2, 5, 0.45));
        config.profiles.put("Build_Tools", ind);

        config.profiles.put("_default", ZombieProfileConfig.createDefaultProfile());

        return config;
    }
}
