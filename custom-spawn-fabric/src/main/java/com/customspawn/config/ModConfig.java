package com.customspawn.config;

import java.util.ArrayList;
import java.util.List;

public class ModConfig {
    public boolean enabled = true;
    public boolean overrideBedSpawn = true;
    public boolean firstJoinEnabled = true;
    public boolean respawnEnabled = true;
    public boolean safeSpawnCheck = true;
    public boolean disablePlayerKnockback = true;
    public List<SpawnPoint> spawnPoints = new ArrayList<>();

    public ModConfig() {
    }

    public static class SpawnPoint {
        public String name = "Default Spawn";
        public String dimension = "minecraft:overworld";
        public double x = 0.0;
        public double y = 64.0;
        public double z = 0.0;
        public int radius = 25;
        public float yaw = 0.0f;
        public float pitch = 0.0f;
        public boolean enabled = true;

        public SpawnPoint() {
        }

        public SpawnPoint(String name, String dimension, double x, double y, double z, int radius, float yaw, float pitch) {
            this.name = name;
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.yaw = yaw;
            this.pitch = pitch;
            this.enabled = true;
        }
    }
}
