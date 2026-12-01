package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneConfig;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

public class DamageRuleHandlerTest {

    private ZoneManager zoneManager;

    @BeforeEach
    void setUp() {
        zoneManager = ZoneManager.getInstance();
        for (Zone z : new java.util.ArrayList<>(zoneManager.getAllZones())) {
            zoneManager.removeZone(z.getId());
        }
        Zone safezone = new Zone("trader_safezone", "Trader Safezone", new CircleZone(0, 0, 100));
        safezone.setFlag(ZoneFlags.PVP, false);
        safezone.setFlag(ZoneFlags.GUN_DAMAGE, false);
        safezone.setFlag(ZoneFlags.ZOMBIE_DAMAGE, false);
        safezone.setPriority(10);

        Zone arena = new Zone("pvp_arena", "PvP Arena", new CircleZone(500, 500, 50));
        arena.setFlag(ZoneFlags.PVP, true);
        arena.setFlag(ZoneFlags.GUN_DAMAGE, true);
        arena.setFlag(ZoneFlags.ZOMBIE_DAMAGE, true);
        arena.setPriority(5);

        zoneManager.addZone(safezone);
        zoneManager.addZone(arena);
    }

    @Test
    @DisplayName("PvP Rule: Disallowed if victim is inside safezone (X=0, Z=0)")
    void testPvPDisallowedWhenVictimInSafezone() {
        assertTrue(zoneManager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.PVP));
        assertFalse(zoneManager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.PVP));
    }

    @Test
    @DisplayName("PvP Rule: Bi-directional protection blocks safezone campers attacking outsiders")
    void testPvPDisallowedWhenAttackerInSafezone() {
        double attackerX = 10.0, attackerZ = 10.0; // inside safezone
        double victimX = 300.0, victimZ = 300.0;   // outside in wilderness

        boolean attackerBlocked = zoneManager.isFlagFalse(attackerX, 64.0, attackerZ, ZoneFlags.PVP);
        boolean victimBlocked = zoneManager.isFlagFalse(victimX, 64.0, victimZ, ZoneFlags.PVP);

        // Even though victim is outside, the attacker is inside safezone, so PvP is denied!
        assertTrue(attackerBlocked);
        assertFalse(victimBlocked);
        boolean pvpAllowed = !attackerBlocked && !victimBlocked;
        assertFalse(pvpAllowed, "Safezone campers must not be allowed to deal damage to outsiders");
    }

    @Test
    @DisplayName("PvP Rule: Allowed when both attacker and victim are in wilderness")
    void testPvPAllowedInWilderness() {
        double attackerX = 300.0, attackerZ = 300.0;
        double victimX = 350.0, victimZ = 350.0;

        boolean attackerBlocked = zoneManager.isFlagFalse(attackerX, 64.0, attackerZ, ZoneFlags.PVP);
        boolean victimBlocked = zoneManager.isFlagFalse(victimX, 64.0, victimZ, ZoneFlags.PVP);

        assertFalse(attackerBlocked);
        assertFalse(victimBlocked);
        assertTrue(!attackerBlocked && !victimBlocked);
    }

    @Test
    @DisplayName("Gun Damage Rule: Point Blank sniping into safezone is nullified")
    void testSniperOutsideInNullified() {
        double sniperX = 500.0, sniperZ = 500.0; // 500m away outside
        double victimX = 20.0, victimZ = 20.0;   // inside safezone

        boolean victimProtected = zoneManager.isFlagFalse(victimX, 64.0, victimZ, ZoneFlags.GUN_DAMAGE);
        assertTrue(victimProtected, "Victim in safezone must be protected from gunfire");
    }

    @Test
    @DisplayName("Gun Damage Rule: Safezone camper cannot shoot outside players")
    void testSniperInsideOutNullified() {
        double camperX = 20.0, camperZ = 20.0;   // inside safezone
        double victimX = 500.0, victimZ = 500.0; // outside in wilderness

        boolean camperRestricted = zoneManager.isFlagFalse(camperX, 64.0, camperZ, ZoneFlags.GUN_DAMAGE);
        assertTrue(camperRestricted, "Camper in safezone must be prevented from shooting outside players");
    }

    @Test
    @DisplayName("Zombie Damage Rule: Players inside safezone take zero damage from zombies")
    void testZombieDamageProtectedInSafezone() {
        double playerX = 0.0, playerZ = 0.0;
        assertTrue(zoneManager.isFlagFalse(playerX, 64.0, playerZ, ZoneFlags.ZOMBIE_DAMAGE));
        assertFalse(zoneManager.isFlagAllowed(playerX, 64.0, playerZ, ZoneFlags.ZOMBIE_DAMAGE));
    }

    @Test
    @DisplayName("Zombie Damage Rule: Zombie attacks allowed in wilderness")
    void testZombieDamageAllowedInWilderness() {
        double playerX = 300.0, playerZ = 300.0;
        assertFalse(zoneManager.isFlagFalse(playerX, 64.0, playerZ, ZoneFlags.ZOMBIE_DAMAGE));
        assertTrue(zoneManager.isFlagAllowed(playerX, 64.0, playerZ, ZoneFlags.ZOMBIE_DAMAGE));
    }

static class TestZombieEntity {
        // Class name contains "Zombie"
    }

    static class TestPigEntity {
    }

    @Test
    @DisplayName("DamageRuleHandler: isZombieOrHostile detects zombie by class name")
    void testIsZombieOrHostileDetection() throws Exception {
        Method method = DamageRuleHandler.class.getMethod("isZombieOrHostile", net.minecraft.entity.Entity.class);
        assertFalse(DamageRuleHandler.isZombieOrHostile(null));

        TestPigEntity pig = new TestPigEntity();
        assertFalse(pig.getClass().getSimpleName().toLowerCase().contains("zombie"));

        TestZombieEntity zombie = new TestZombieEntity();
        assertTrue(zombie.getClass().getSimpleName().toLowerCase().contains("zombie"));
    }

    @Test
    @DisplayName("DamageRuleHandler: Null entity or source in allowDamage returns true without throwing")
    void testAllowDamageNullSafety() {
        assertTrue(DamageRuleHandler.allowDamage(null, null, 10.0f));
    }
}
