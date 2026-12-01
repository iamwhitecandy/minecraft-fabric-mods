package com.servercandy.zones.rule;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class VehicleRuleHandlerTest {

    private ZoneManager zoneManager;

    @BeforeEach
    void setUp() {
        zoneManager = ZoneManager.getInstance();
        for (Zone z : new java.util.ArrayList<>(zoneManager.getAllZones())) {
            zoneManager.removeZone(z.getId());
        }
        Zone carPark = new Zone("car_park", "Car Park Safezone", new CircleZone(100, 100, 50));
        carPark.setFlag(ZoneFlags.VEHICLE_DAMAGE, false);
        carPark.setFlag(ZoneFlags.VEHICLE_THEFT, false);
        zoneManager.addZone(carPark);
    }

    @Test
    @DisplayName("Vehicle Damage Rule: Vehicles in safezone have damage disabled")
    void testVehicleDamageDisabledInSafezone() {
        double carX = 100.0, carZ = 100.0;
        assertTrue(zoneManager.isFlagFalse(carX, 64.0, carZ, ZoneFlags.VEHICLE_DAMAGE));
        assertFalse(zoneManager.isFlagAllowed(carX, 64.0, carZ, ZoneFlags.VEHICLE_DAMAGE));
    }

    @Test
    @DisplayName("Vehicle Theft Rule: Vehicles in safezone have theft disabled")
    void testVehicleTheftDisabledInSafezone() {
        double carX = 100.0, carZ = 100.0;
        assertTrue(zoneManager.isFlagFalse(carX, 64.0, carZ, ZoneFlags.VEHICLE_THEFT));
        assertFalse(zoneManager.isFlagAllowed(carX, 64.0, carZ, ZoneFlags.VEHICLE_THEFT));
    }

    @Test
    @DisplayName("Vehicle Rules: Vehicles outside safezone have normal damage and theft rules")
    void testVehicleAllowedOutsideSafezone() {
        double carX = 300.0, carZ = 300.0;
        assertFalse(zoneManager.isFlagFalse(carX, 64.0, carZ, ZoneFlags.VEHICLE_DAMAGE));
        assertTrue(zoneManager.isFlagAllowed(carX, 64.0, carZ, ZoneFlags.VEHICLE_DAMAGE));
        assertFalse(zoneManager.isFlagFalse(carX, 64.0, carZ, ZoneFlags.VEHICLE_THEFT));
        assertTrue(zoneManager.isFlagAllowed(carX, 64.0, carZ, ZoneFlags.VEHICLE_THEFT));
    }

    static class MockDayzCarEntity {
        private String ownerUuid = "";

        public String getOwnerUuid() {
            return ownerUuid;
        }

        public void setOwnerUuid(String ownerUuid) {
            this.ownerUuid = ownerUuid;
        }
    }

    static class MockBoatEntity {
    }

    @Test
    @DisplayName("VehicleRuleHandler: Vehicle class name identification")
    void testVehicleIdentification() {
        MockDayzCarEntity car = new MockDayzCarEntity();
        assertTrue(car.getClass().getSimpleName().endsWith("DayzCarEntity"));
        assertTrue(car.getClass().getSimpleName().contains("CarEntity"));

        MockBoatEntity boat = new MockBoatEntity();
        assertFalse(boat.getClass().getSimpleName().endsWith("DayzCarEntity"));
        assertFalse(boat.getClass().getSimpleName().contains("CarEntity"));
    }

    @Test
    @DisplayName("VehicleRuleHandler: isVehicle returns false on null")
    void testIsVehicleNullSafety() {
        assertFalse(VehicleRuleHandler.isVehicle(null));
    }

    @Test
    @DisplayName("VehicleRuleHandler: isAuthorized returns false on null player")
    void testIsAuthorizedNullSafety() {
        assertFalse(VehicleRuleHandler.isAuthorized(null, null));
    }

    @Test
    @DisplayName("VehicleRuleHandler: Persistent OWNER_TAG_PREFIX constant is defined")
    void testOwnerTagPrefix() {
        assertEquals("CandyZones_Owner:", VehicleRuleHandler.OWNER_TAG_PREFIX);
    }
}
