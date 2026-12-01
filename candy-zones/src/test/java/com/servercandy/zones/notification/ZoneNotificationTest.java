package com.servercandy.zones.notification;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.model.Zone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ZoneNotificationTest {

    private ZoneManager zoneManager;

    @BeforeEach
    void setUp() {
        zoneManager = ZoneManager.getInstance();
        for (Zone z : new java.util.ArrayList<>(zoneManager.getAllZones())) {
            zoneManager.removeZone(z.getId());
        }
        ZoneNotificationHandler.clearTracking();
    }

    @Test
    @DisplayName("Zone tracking state initialization and reset")
    void testTrackingLifecycle() {
        UUID playerUuid = UUID.randomUUID();
        assertNull(ZoneNotificationHandler.getTrackedZoneId(playerUuid));

        ZoneNotificationHandler.clearTracking();
        assertNull(ZoneNotificationHandler.getTrackedZoneId(playerUuid));
    }

    @Test
    @DisplayName("Zone notification template getters and setters")
    void testNotificationTemplates() {
        Zone zone = new Zone("safe_test", "Safe Test", new CircleZone(0, 0, 50));
        zone.setEnterTitle("§a§l[ СЕЙВЗОНА ]");
        zone.setEnterSubtitle("§7Добро пожаловать");
        zone.setEnterActionBar("§aВы вошли в безопасную зону");
        zone.setExitTitle("§c§l[ ОПАСНОСТЬ ]");
        zone.setExitSubtitle("§cВы покинули безопасную зону");
        zone.setExitActionBar("§cВнимание: PvP включено");

        assertEquals("§a§l[ СЕЙВЗОНА ]", zone.getEnterTitle());
        assertEquals("§7Добро пожаловать", zone.getEnterSubtitle());
        assertEquals("§aВы вошли в безопасную зону", zone.getEnterActionBar());
        assertEquals("§c§l[ ОПАСНОСТЬ ]", zone.getExitTitle());
        assertEquals("§cВы покинули безопасную зону", zone.getExitSubtitle());
        assertEquals("§cВнимание: PvP включено", zone.getExitActionBar());
    }
}
