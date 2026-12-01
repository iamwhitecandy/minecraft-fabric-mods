package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BuildRuleHandlerTest {

    private ZoneManager zoneManager;

    @BeforeEach
    void setUp() {
        zoneManager = ZoneManager.getInstance();
        for (Zone z : new java.util.ArrayList<>(zoneManager.getAllZones())) {
            zoneManager.removeZone(z.getId());
        }
        // Rectangle no-build zone from X: -100 to 100, Z: -100 to 100
        Zone cityNoBuild = new Zone("city_no_build", "City No-Build Zone",
                new RectangleZone(-100, 100, -100, 100, -64.0, 320.0));
        cityNoBuild.setFlag(ZoneFlags.BUILDING, false);
        cityNoBuild.setFlag(ZoneFlags.SET_SPAWN, false);
        cityNoBuild.setFlag(ZoneFlags.PVP, true);
        zoneManager.addZone(cityNoBuild);
    }

    @Test
    @DisplayName("Building Rule: Block placement is disabled in city_no_build zone")
    void testBuildingDisabledInZone() {
        double blockX = 0.0, blockY = 64.0, blockZ = 0.0;
        assertTrue(zoneManager.isFlagFalse(blockX, blockY, blockZ, ZoneFlags.BUILDING));
        assertFalse(zoneManager.isFlagAllowed(blockX, blockY, blockZ, ZoneFlags.BUILDING));
    }

    @Test
    @DisplayName("Building Rule: Block placement is allowed outside city_no_build zone")
    void testBuildingAllowedOutsideZone() {
        double blockX = 200.0, blockY = 64.0, blockZ = 200.0;
        assertFalse(zoneManager.isFlagFalse(blockX, blockY, blockZ, ZoneFlags.BUILDING));
        assertTrue(zoneManager.isFlagAllowed(blockX, blockY, blockZ, ZoneFlags.BUILDING));
    }

    @Test
    @DisplayName("Spawn Rule: Spawn setting is disabled in city_no_build zone")
    void testSpawnSettingDisabledInZone() {
        double bedX = 10.0, bedY = 64.0, bedZ = 10.0;
        assertTrue(zoneManager.isFlagFalse(bedX, bedY, bedZ, ZoneFlags.SET_SPAWN));
        assertFalse(zoneManager.isFlagAllowed(bedX, bedY, bedZ, ZoneFlags.SET_SPAWN));
    }

    @Test
    @DisplayName("Spawn Rule: Spawn setting is allowed outside restricted zone")
    void testSpawnSettingAllowedOutsideZone() {
        double bedX = 200.0, bedY = 64.0, bedZ = 200.0;
        assertFalse(zoneManager.isFlagFalse(bedX, bedY, bedZ, ZoneFlags.SET_SPAWN));
        assertTrue(zoneManager.isFlagAllowed(bedX, bedY, bedZ, ZoneFlags.SET_SPAWN));
    }

    @Test
    @DisplayName("Mixed Flags: City zone permits PvP while restricting building and respawn")
    void testMixedCityFlags() {
        double x = 0.0, y = 64.0, z = 0.0;
        assertTrue(zoneManager.isFlagFalse(x, y, z, ZoneFlags.BUILDING));
        assertTrue(zoneManager.isFlagFalse(x, y, z, ZoneFlags.SET_SPAWN));
        assertFalse(zoneManager.isFlagFalse(x, y, z, ZoneFlags.PVP));
        assertTrue(zoneManager.isFlagAllowed(x, y, z, ZoneFlags.PVP));
    }

    @Test
    @DisplayName("SpawnRuleHandler: Null safety checks on allowSettingSpawn and allowSleeping")
    void testSpawnRuleHandlerNullSafety() {
        assertTrue(SpawnRuleHandler.allowSettingSpawn(null, null));
        assertNull(SpawnRuleHandler.allowSleeping(null, null));
    }

    @Test
    @DisplayName("BuildRuleHandler: beforeBlockBreak returns true on null parameters")
    void testBuildRuleHandlerNullSafety() {
        assertTrue(BuildRuleHandler.beforeBlockBreak(null, null, null, null, null));
    }
}
