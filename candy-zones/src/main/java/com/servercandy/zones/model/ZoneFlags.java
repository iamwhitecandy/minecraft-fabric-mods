package com.servercandy.zones.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class ZoneFlags {
    public static final String PVP = "pvp";
    public static final String GUN_DAMAGE = "gun_damage";
    public static final String VEHICLE_DAMAGE = "vehicle_damage";
    public static final String VEHICLE_THEFT = "vehicle_theft";
    public static final String ZOMBIE_SPAWN = "zombie_spawn";
    public static final String ZOMBIE_DAMAGE = "zombie_damage";
    public static final String BUILDING = "building";
    public static final String SET_SPAWN = "set_spawn";

    public static final Set<String> ALL_FLAGS = Set.of(
            PVP, GUN_DAMAGE, VEHICLE_DAMAGE, VEHICLE_THEFT,
            ZOMBIE_SPAWN, ZOMBIE_DAMAGE, BUILDING, SET_SPAWN
    );

    private ZoneFlags() {
    }

    public static boolean isValidFlag(String flag) {
        return flag != null && ALL_FLAGS.contains(flag.toLowerCase());
    }

    public static boolean isValid(String flag) {
        return isValidFlag(flag);
    }

    public static boolean getDefault(String flag) {
        return true;
    }

    public static Map<String, Boolean> createDefaultSafezoneFlags() {
        Map<String, Boolean> flags = new LinkedHashMap<>();
        flags.put(PVP, false);
        flags.put(GUN_DAMAGE, false);
        flags.put(VEHICLE_DAMAGE, false);
        flags.put(VEHICLE_THEFT, false);
        flags.put(ZOMBIE_SPAWN, false);
        flags.put(ZOMBIE_DAMAGE, false);
        flags.put(BUILDING, false);
        flags.put(SET_SPAWN, false);
        return flags;
    }

    public static Map<String, Boolean> createDefaultCityFlags() {
        Map<String, Boolean> flags = new LinkedHashMap<>();
        flags.put(PVP, true);
        flags.put(GUN_DAMAGE, true);
        flags.put(VEHICLE_DAMAGE, true);
        flags.put(VEHICLE_THEFT, true);
        flags.put(ZOMBIE_SPAWN, true);
        flags.put(ZOMBIE_DAMAGE, true);
        flags.put(BUILDING, false);
        flags.put(SET_SPAWN, false);
        return flags;
    }

    public static Set<String> getAllFlags() {
        return Collections.unmodifiableSet(ALL_FLAGS);
    }
}
