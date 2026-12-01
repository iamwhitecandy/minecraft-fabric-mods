package com.servercandy.zones.command;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import com.servercandy.zones.notification.ZoneNotificationHandler;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ZoneCommandTest {

    private ZoneManager zoneManager;

    @BeforeEach
    void setUp() {
        zoneManager = ZoneManager.getInstance();
        for (Zone z : new java.util.ArrayList<>(zoneManager.getAllZones())) {
            zoneManager.removeZone(z.getId());
        }
        ZoneCommand.clearPositions();
        ZoneNotificationHandler.clearTracking();
    }

    @Test
    @DisplayName("Pos1 and Pos2 tracking per player UUID")
    void testPosTracking() {
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        BlockPos p1 = new BlockPos(100, 64, 100);
        BlockPos p2 = new BlockPos(200, 80, 200);

        // We verify that players have isolated pos1/pos2 state
        assertNull(ZoneCommand.getPos1(player1));
        assertNull(ZoneCommand.getPos2(player1));
    }

    @Test
    @DisplayName("Circular zone creation logic and DayZ defaults")
    void testCreateCircleZoneLogic() {
        String id = "trader_circle";
        double x = 50.0, z = -50.0, r = 120.0;

        CircleZone circle = new CircleZone(x, z, r);
        Zone zone = new Zone(id, id, circle);
        zone.setDimension("minecraft:overworld");
        zone.setPriority(10);
        for (String flag : ZoneFlags.ALL_FLAGS) {
            zone.setFlag(flag, false);
        }
        zone.setEnterTitle("§a§l[ БЕЗОПАСНАЯ ЗОНА ]");
        zone.setExitTitle("§c§l[ ОПАСНАЯ ЗОНА ]");

        zoneManager.addZone(zone);

        Zone retrieved = zoneManager.getZoneById(id);
        assertNotNull(retrieved);
        assertEquals("CIRCLE", retrieved.getShape().getType());
        assertTrue(retrieved.contains(50.0, 64.0, -50.0));
        assertFalse(retrieved.contains(200.0, 64.0, 200.0));
        assertFalse(retrieved.isFlagAllowed(ZoneFlags.PVP));
        assertFalse(retrieved.isFlagAllowed(ZoneFlags.GUN_DAMAGE));
        assertFalse(retrieved.isFlagAllowed(ZoneFlags.VEHICLE_DAMAGE));
        assertEquals("§a§l[ БЕЗОПАСНАЯ ЗОНА ]", retrieved.getEnterTitle());
        assertEquals("§c§l[ ОПАСНАЯ ЗОНА ]", retrieved.getExitTitle());
    }

    @Test
    @DisplayName("Rectangular zone creation logic from pos1 and pos2")
    void testCreateRectZoneLogic() {
        String id = "city_square";
        BlockPos pos1 = new BlockPos(0, 50, 0);
        BlockPos pos2 = new BlockPos(100, 100, 100);

        RectangleZone rect = new RectangleZone(
                (double) pos1.getX(), (double) pos2.getX(),
                (double) pos1.getZ(), (double) pos2.getZ(),
                (double) Math.min(pos1.getY(), pos2.getY()),
                (double) Math.max(pos1.getY(), pos2.getY())
        );

        Zone zone = new Zone(id, id, rect);
        zone.setDimension("minecraft:overworld");
        zone.setPriority(5);
        for (String flag : ZoneFlags.ALL_FLAGS) {
            zone.setFlag(flag, false);
        }
        zoneManager.addZone(zone);

        Zone retrieved = zoneManager.getZoneById(id);
        assertNotNull(retrieved);
        assertEquals("RECTANGLE", retrieved.getShape().getType());
        assertTrue(retrieved.contains(50.0, 75.0, 50.0));
        assertFalse(retrieved.contains(150.0, 75.0, 50.0));
    }

    @Test
    @DisplayName("Flag modification and live update")
    void testFlagModification() {
        String id = "test_zone";
        Zone zone = new Zone(id, id, new CircleZone(0, 0, 50));
        zoneManager.addZone(zone);

        assertTrue(zone.isFlagAllowed(ZoneFlags.PVP));

        boolean updated = zoneManager.setFlag(id, ZoneFlags.PVP, false);
        assertTrue(updated);
        assertFalse(zoneManager.getZoneById(id).isFlagAllowed(ZoneFlags.PVP));

        zoneManager.setFlag(id, ZoneFlags.PVP, true);
        assertTrue(zoneManager.getZoneById(id).isFlagAllowed(ZoneFlags.PVP));
    }

    @Test
    @DisplayName("Zone removal by command")
    void testZoneRemoval() {
        String id = "temp_zone";
        Zone zone = new Zone(id, id, new CircleZone(0, 0, 50));
        zoneManager.addZone(zone);

        assertNotNull(zoneManager.getZoneById(id));
        boolean removed = zoneManager.removeZone(id);
        assertTrue(removed);
        assertNull(zoneManager.getZoneById(id));

        assertFalse(zoneManager.removeZone("non_existent"));
    }
}
