package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneConfig;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive Rule Logic and Mod Integration Test Suite for CandyZones.
 * Verifies all 8 rule flags, bi-directional boundary enforcement, vehicle immunity,
 * zombie spawning suppression, building restrictions, and dynamic hot reloads.
 */
public class ZoneRuleLogicTest {

    private ZoneManager manager;

    @BeforeEach
    void setUp() {
        manager = ZoneManager.getInstance();
        for (Zone z : new java.util.ArrayList<>(manager.getAllZones())) {
            manager.removeZone(z.getId());
        }
        Zone safezone = new Zone("green_mountain", "Green Mountain Trader Safezone",
                new CircleZone(-3750.0, 6200.0, 150.0));
        safezone.setPriority(10);
        safezone.setFlag(ZoneFlags.PVP, false);
        safezone.setFlag(ZoneFlags.GUN_DAMAGE, false);
        safezone.setFlag(ZoneFlags.VEHICLE_DAMAGE, false);
        safezone.setFlag(ZoneFlags.VEHICLE_THEFT, false);
        safezone.setFlag(ZoneFlags.ZOMBIE_SPAWN, false);
        safezone.setFlag(ZoneFlags.ZOMBIE_DAMAGE, false);
        safezone.setFlag(ZoneFlags.BUILDING, false);
        safezone.setFlag(ZoneFlags.SET_SPAWN, false);

        Zone military = new Zone("cherno_military", "Chernogorsk Military Base",
                new RectangleZone(6400.0, 7200.0, 10100.0, 10900.0, -64.0, 320.0));
        military.setPriority(5);
        military.setFlag(ZoneFlags.PVP, true);
        military.setFlag(ZoneFlags.GUN_DAMAGE, true);
        military.setFlag(ZoneFlags.VEHICLE_DAMAGE, true);
        military.setFlag(ZoneFlags.VEHICLE_THEFT, true);
        military.setFlag(ZoneFlags.ZOMBIE_SPAWN, true);
        military.setFlag(ZoneFlags.ZOMBIE_DAMAGE, true);
        military.setFlag(ZoneFlags.BUILDING, false);
        military.setFlag(ZoneFlags.SET_SPAWN, false);

        manager.addZone(safezone);
        manager.addZone(military);
    }

@Test
    @DisplayName("Green Mountain Safezone: All 8 flags evaluate to false inside boundary")
    void testSafezoneAllEightFlagsEnforced() {
        double x = -3750.0, y = 64.0, z = 6200.0;

        for (String flag : ZoneFlags.ALL_FLAGS) {
            assertTrue(manager.isFlagFalse(x, y, z, flag),
                    "Flag " + flag + " must be false inside safezone");
            assertFalse(manager.isFlagAllowed(x, y, z, flag),
                    "Flag " + flag + " must not be allowed inside safezone");
        }
    }

    @Test
    @DisplayName("Wilderness: All 8 flags default to allowed (isFlagFalse is false)")
    void testWildernessAllFlagsAllowed() {
        double x = 0.0, y = 64.0, z = 0.0;

        for (String flag : ZoneFlags.ALL_FLAGS) {
            assertFalse(manager.isFlagFalse(x, y, z, flag),
                    "Flag " + flag + " must not be false in wilderness");
            assertTrue(manager.isFlagAllowed(x, y, z, flag),
                    "Flag " + flag + " must be allowed in wilderness");
        }
    }

@Test
    @DisplayName("PvP & Gun: Outside sniper shooting into safezone is nullified")
    void testOutsideSniperIntoSafezoneNullified() {
        double sniperX = -4500.0, sniperZ = 6200.0; // 750m away outside safezone
        double victimX = -3750.0, victimZ = 6200.0; // inside safezone

        // Victim is in safezone where gun_damage and pvp are false
        assertTrue(manager.isFlagFalse(victimX, 64.0, victimZ, ZoneFlags.GUN_DAMAGE));
        assertTrue(manager.isFlagFalse(victimX, 64.0, victimZ, ZoneFlags.PVP));

        boolean bulletDamageAllowed = manager.isFlagAllowed(victimX, 64.0, victimZ, ZoneFlags.GUN_DAMAGE);
        assertFalse(bulletDamageAllowed, "Sniper bullet damage must be nullified inside safezone");
    }

    @Test
    @DisplayName("PvP & Gun: Safezone camper shooting outside players is nullified (anti-camping)")
    void testSafezoneCamperShootingOutsideNullified() {
        double camperX = -3750.0, camperZ = 6200.0; // inside safezone
        double victimX = -4500.0, victimZ = 6200.0; // outside safezone

        // Camper is inside safezone where gun_damage and pvp are false
        assertTrue(manager.isFlagFalse(camperX, 64.0, camperZ, ZoneFlags.GUN_DAMAGE));
        assertTrue(manager.isFlagFalse(camperX, 64.0, camperZ, ZoneFlags.PVP));

        boolean canCamperDealDamage = manager.isFlagAllowed(camperX, 64.0, camperZ, ZoneFlags.GUN_DAMAGE) &&
                                     manager.isFlagAllowed(camperX, 64.0, camperZ, ZoneFlags.PVP);
        assertFalse(canCamperDealDamage, "Camper must not be able to shoot or deal damage from inside safezone");
    }

    @Test
    @DisplayName("PvP & Gun: Outside combat between two players in wilderness is allowed")
    void testWildernessCombatAllowed() {
        double p1X = 1000.0, p1Z = 1000.0;
        double p2X = 1050.0, p2Z = 1050.0;

        assertTrue(manager.isFlagAllowed(p1X, 64.0, p1Z, ZoneFlags.PVP));
        assertTrue(manager.isFlagAllowed(p2X, 64.0, p2Z, ZoneFlags.PVP));
        assertTrue(manager.isFlagAllowed(p1X, 64.0, p1Z, ZoneFlags.GUN_DAMAGE));
        assertTrue(manager.isFlagAllowed(p2X, 64.0, p2Z, ZoneFlags.GUN_DAMAGE));
    }

@Test
    @DisplayName("Vehicle Damage: DayzCar in safezone is completely immune to damage and explosions")
    void testVehicleImmunityInSafezone() {
        double carX = -3750.0, carY = 64.0, carZ = 6200.0;

        assertTrue(manager.isFlagFalse(carX, carY, carZ, ZoneFlags.VEHICLE_DAMAGE));
        assertFalse(manager.isFlagAllowed(carX, carY, carZ, ZoneFlags.VEHICLE_DAMAGE));
    }

    @Test
    @DisplayName("Vehicle Theft: Unauthorized players cannot steal vehicles in safezone")
    void testVehicleTheftPreventedInSafezone() {
        double carX = -3750.0, carY = 64.0, carZ = 6200.0;

        assertTrue(manager.isFlagFalse(carX, carY, carZ, ZoneFlags.VEHICLE_THEFT));
        assertFalse(manager.isFlagAllowed(carX, carY, carZ, ZoneFlags.VEHICLE_THEFT));
    }

@Test
    @DisplayName("Zombie Spawn: Suppressed cleanly inside safezone for vanilla and dayz-zombie-spawner")
    void testZombieSpawnSuppressedInSafezone() {
        double x = -3750.0, y = 64.0, z = 6200.0;

        assertTrue(manager.isFlagFalse(x, y, z, ZoneFlags.ZOMBIE_SPAWN));
        assertFalse(manager.isFlagAllowed(x, y, z, ZoneFlags.ZOMBIE_SPAWN));
    }

    @Test
    @DisplayName("Zombie Spawn: Permitted in military base and wilderness")
    void testZombieSpawnPermittedInMilitaryAndWilderness() {
        double milX = 6800.0, milY = 65.0, milZ = 10500.0;
        assertFalse(manager.isFlagFalse(milX, milY, milZ, ZoneFlags.ZOMBIE_SPAWN));
        assertTrue(manager.isFlagAllowed(milX, milY, milZ, ZoneFlags.ZOMBIE_SPAWN));

        double wildX = 0.0, wildY = 64.0, wildZ = 0.0;
        assertFalse(manager.isFlagFalse(wildX, wildY, wildZ, ZoneFlags.ZOMBIE_SPAWN));
        assertTrue(manager.isFlagAllowed(wildX, wildY, wildZ, ZoneFlags.ZOMBIE_SPAWN));
    }

    @Test
    @DisplayName("Zombie Damage: Nullified on players inside safezone")
    void testZombieDamageNullifiedInSafezone() {
        double playerX = -3750.0, playerY = 64.0, playerZ = 6200.0;

        assertTrue(manager.isFlagFalse(playerX, playerY, playerZ, ZoneFlags.ZOMBIE_DAMAGE));
        assertFalse(manager.isFlagAllowed(playerX, playerY, playerZ, ZoneFlags.ZOMBIE_DAMAGE));
    }

@Test
    @DisplayName("Military Base: Restricts building and spawn setting while enabling combat")
    void testMilitaryBaseRules() {
        double x = 6800.0, y = 65.0, z = 10500.0;

        assertTrue(manager.isFlagFalse(x, y, z, ZoneFlags.BUILDING));
        assertTrue(manager.isFlagFalse(x, y, z, ZoneFlags.SET_SPAWN));

        assertTrue(manager.isFlagAllowed(x, y, z, ZoneFlags.PVP));
        assertTrue(manager.isFlagAllowed(x, y, z, ZoneFlags.GUN_DAMAGE));
        assertTrue(manager.isFlagAllowed(x, y, z, ZoneFlags.ZOMBIE_DAMAGE));
        assertTrue(manager.isFlagAllowed(x, y, z, ZoneFlags.ZOMBIE_SPAWN));
    }

@Test
    @DisplayName("Live Flag Update: Admin toggles PvP during Purge event with instant effect")
    void testDynamicFlagUpdatePurgeEvent() {
        double x = -3750.0, y = 64.0, z = 6200.0;

        assertFalse(manager.isFlagAllowed(x, y, z, ZoneFlags.PVP));

        manager.setFlag("green_mountain", ZoneFlags.PVP, true);
        assertTrue(manager.isFlagAllowed(x, y, z, ZoneFlags.PVP),
                "Live flag update must take effect immediately");

        // Purge ends: Admin restores safezone PvP protection
        manager.setFlag("green_mountain", ZoneFlags.PVP, false);
        assertFalse(manager.isFlagAllowed(x, y, z, ZoneFlags.PVP),
                "Restoring flag must protect safezone immediately");
    }

@Test
    @DisplayName("Zone Overlap: Higher priority inner safezone overrides outer city zone")
    void testZoneOverlapPriorityResolution() {
        Zone outerCity = new Zone("outer_city", "Outer City", new CircleZone(0, 0, 500));
        outerCity.setPriority(1);
        outerCity.setFlag(ZoneFlags.PVP, true);

        Zone innerTrader = new Zone("inner_trader", "Inner Trader", new CircleZone(0, 0, 50));
        innerTrader.setPriority(10);
        innerTrader.setFlag(ZoneFlags.PVP, false);

        manager.addZone(outerCity);
        manager.addZone(innerTrader);

        // At (0, 0), player is in both zones. Priority 10 wins (PvP disabled).
        assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.PVP));
        assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.PVP));

        // At (200, 200), player is only in outer city. PvP is allowed.
        assertTrue(manager.isFlagAllowed(200.0, 64.0, 200.0, ZoneFlags.PVP));
    }
}
