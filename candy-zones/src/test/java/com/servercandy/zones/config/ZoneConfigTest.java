package com.servercandy.zones.config;

import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Zone Configuration and Manager Unit Tests")
class ZoneConfigTest {

    @Nested
    @DisplayName("GSON Serialization & Polymorphism Tests")
    class SerializationTests {

        @Test
        @DisplayName("Test default config contains trader safezone and city no-build zone")
        void testDefaultConfigCreation() {
            ZoneConfig config = ZoneConfig.createDefault();
            assertNotNull(config);
            assertEquals(2, config.getZones().size());

            Zone trader = config.getZones().stream()
                    .filter(z -> "trader".equals(z.getId()))
                    .findFirst()
                    .orElse(null);
            assertNotNull(trader);
            assertEquals("Trader Safezone", trader.getName());
            assertEquals("minecraft:overworld", trader.getDimension());
            assertEquals(10, trader.getPriority());
            assertTrue(trader.isEnabled());
            assertInstanceOf(CircleZone.class, trader.getShape());
            CircleZone circle = (CircleZone) trader.getShape();
            assertEquals(50.0, circle.getRadius());
            assertEquals(Boolean.FALSE, trader.getFlag(ZoneFlags.PVP));
            assertEquals(Boolean.FALSE, trader.getFlag(ZoneFlags.GUN_DAMAGE));
            assertEquals(Boolean.FALSE, trader.getFlag(ZoneFlags.BUILDING));
            assertEquals("§a[✔] Зелёная зона", trader.getEnterTitle());

            Zone city = config.getZones().stream()
                    .filter(z -> "city_no_build".equals(z.getId()))
                    .findFirst()
                    .orElse(null);
            assertNotNull(city);
            assertEquals("City Exclusion Zone", city.getName());
            assertEquals(0, city.getPriority());
            assertInstanceOf(RectangleZone.class, city.getShape());
            RectangleZone rect = (RectangleZone) city.getShape();
            assertEquals(-500.0, rect.getMinX());
            assertEquals(500.0, rect.getMaxX());
            assertEquals(Boolean.TRUE, city.getFlag(ZoneFlags.PVP));
            assertEquals(Boolean.FALSE, city.getFlag(ZoneFlags.BUILDING));
        }

        @Test
        @DisplayName("Test GSON roundtrip serialization of polymorphic shapes and zones")
        void testGsonRoundtrip() {
            ZoneConfig original = ZoneConfig.createDefault();
            String json = original.toJson();
            assertNotNull(json);
            assertTrue(json.contains("\"type\": \"CIRCLE\""));
            assertTrue(json.contains("\"type\": \"RECTANGLE\""));

            ZoneConfig deserialized = ZoneConfig.fromJson(json);
            assertNotNull(deserialized);
            assertEquals(2, deserialized.getZones().size());

            Zone z1 = deserialized.getZones().get(0);
            assertInstanceOf(CircleZone.class, z1.getShape());
            CircleZone circle = (CircleZone) z1.getShape();
            assertEquals(50.0, circle.getRadius());

            Zone z2 = deserialized.getZones().get(1);
            assertInstanceOf(RectangleZone.class, z2.getShape());
            RectangleZone rect = (RectangleZone) z2.getShape();
            assertEquals(-500.0, rect.getMinX());
            assertEquals(500.0, rect.getMaxX());
        }

        @Test
        @DisplayName("Test resilient deserialization of alternative survey schema")
        void testAlternativeSchemaDeserialization() {
            String surveyJson = """
                    {
                      "zones": [
                        {
                          "id": "survey_circle",
                          "name": "Survey Safezone",
                          "enabled": true,
                          "priority": 5,
                          "dimension": "minecraft:overworld",
                          "shape": "CIRCLE",
                          "circle": {
                            "x": 100.0,
                            "z": -200.0,
                            "radius": 75.0,
                            "min_y": 0.0,
                            "max_y": 128.0
                          },
                          "flags": {
                            "pvp": false,
                            "gun_damage": false
                          },
                          "notifications": {
                            "enter_title": "Custom Title",
                            "enter_actionbar": "Custom Action Bar"
                          }
                        }
                      ]
                    }
                    """;

            ZoneConfig config = ZoneConfig.fromJson(surveyJson);
            assertNotNull(config);
            assertEquals(1, config.getZones().size());

            Zone zone = config.getZones().get(0);
            assertEquals("survey_circle", zone.getId());
            assertEquals("Survey Safezone", zone.getName());
            assertEquals(5, zone.getPriority());
            assertInstanceOf(CircleZone.class, zone.getShape());

            CircleZone shape = (CircleZone) zone.getShape();
            assertEquals(100.0, shape.getCenterX());
            assertEquals(-200.0, shape.getCenterZ());
            assertEquals(75.0, shape.getRadius());
            assertEquals(0.0, shape.getMinY());
            assertEquals(128.0, shape.getMaxY());

            assertEquals(Boolean.FALSE, zone.getFlag("pvp"));
            assertEquals("Custom Title", zone.getEnterTitle());
            assertEquals("Custom Action Bar", zone.getEnterActionBar());
        }
    }

    @Nested
    @DisplayName("ZoneManager Engine Tests")
    class ZoneManagerTests {

        @Test
        @DisplayName("Test default config file generation when absent")
        void testDefaultGeneration(@TempDir Path tempDir) {
            Path testFile = tempDir.resolve("candy_zones.json");
            assertFalse(Files.exists(testFile));

            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(testFile);

            boolean loaded = manager.load();
            assertTrue(loaded);
            assertTrue(Files.exists(testFile));

            assertEquals(2, manager.getAllZones().size());
            assertTrue(manager.getZone("trader").isPresent());
            assertTrue(manager.getZone("city_no_build").isPresent());
        }

        @Test
        @DisplayName("Test zone CRUD operations: addZone, removeZone, getZone, setFlag")
        void testCrudOperations(@TempDir Path tempDir) {
            Path testFile = tempDir.resolve("candy_zones_crud.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(testFile);
            manager.load();

            Zone arena = new Zone("pvp_arena", "Deathmatch Arena", new CircleZone(0.0, 0.0, 20.0))
                    .withPriority(20)
                    .withDimension("minecraft:overworld");
            arena.setFlag(ZoneFlags.PVP, true);
            arena.setFlag(ZoneFlags.GUN_DAMAGE, true);

            manager.addZone(arena);
            assertEquals(3, manager.getAllZones().size());
            Optional<Zone> retrieved = manager.getZone("pvp_arena");
            assertTrue(retrieved.isPresent());
            assertEquals("Deathmatch Arena", retrieved.get().getName());

            boolean flagUpdated = manager.setFlag("pvp_arena", ZoneFlags.BUILDING, false);
            assertTrue(flagUpdated);
            assertEquals(Boolean.FALSE, manager.getZoneById("pvp_arena").getFlag(ZoneFlags.BUILDING));

            boolean removed = manager.removeZone("pvp_arena");
            assertTrue(removed);
            assertFalse(manager.getZone("pvp_arena").isPresent());
            assertEquals(2, manager.getAllZones().size());

            assertFalse(manager.removeZone("non_existent"));
        }

        @Test
        @DisplayName("Test atomic hot reload and error resilience with invalid JSON")
        void testHotReloadAndCorruptedJson(@TempDir Path tempDir) throws IOException {
            Path testFile = tempDir.resolve("candy_zones_reload.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(testFile);
            manager.load();
            assertEquals(2, manager.getAllZones().size());

            Files.writeString(testFile, "{ invalid json content !!!");

            // Hot reload should fail safely and retain existing active zones
            boolean reloadResult = manager.reload();
            assertFalse(reloadResult);
            assertEquals(2, manager.getAllZones().size());
            assertTrue(manager.getZone("trader").isPresent());

            ZoneConfig newConfig = new ZoneConfig(List.of(
                    new Zone("only_one", "Single Zone", new CircleZone(0.0, 0.0, 10.0))
            ));
            Files.writeString(testFile, newConfig.toJson());

            // Reload should succeed and switch to 1 zone
            boolean reloadSuccess = manager.reload();
            assertTrue(reloadSuccess);
            assertEquals(1, manager.getAllZones().size());
            assertTrue(manager.getZone("only_one").isPresent());
        }

        @Test
        @DisplayName("Test spatial queries and priority-based flag resolution")
        void testSpatialQueriesAndPriority(@TempDir Path tempDir) {
            Path testFile = tempDir.resolve("candy_zones_spatial.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(testFile);
            manager.load(); // Default config: trader safezone (r=50, priority=10, pvp=false), city (-500..500, priority=0, pvp=true, building=false)

            List<Zone> zonesAtCenter = manager.getZonesAt(0.0, 64.0, 0.0);
            assertEquals(2, zonesAtCenter.size());
            // Must be sorted by descending priority (trader priority 10 first, then city priority 0)
            assertEquals("trader", zonesAtCenter.get(0).getId());
            assertEquals("city_no_build", zonesAtCenter.get(1).getId());

            // Because trader has priority 10 and sets pvp: false, isFlagFalse("pvp") must be TRUE
            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.PVP));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.PVP));

            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.BUILDING));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.BUILDING));

            List<Zone> zonesAtSuburbs = manager.getZonesAt(200.0, 64.0, 200.0);
            assertEquals(1, zonesAtSuburbs.size());
            assertEquals("city_no_build", zonesAtSuburbs.get(0).getId());

            assertFalse(manager.isFlagFalse(200.0, 64.0, 200.0, ZoneFlags.PVP));
            assertTrue(manager.isFlagAllowed(200.0, 64.0, 200.0, ZoneFlags.PVP));

            assertTrue(manager.isFlagFalse(200.0, 64.0, 200.0, ZoneFlags.BUILDING));
            assertFalse(manager.isFlagAllowed(200.0, 64.0, 200.0, ZoneFlags.BUILDING));

            List<Zone> wilderness = manager.getZonesAt(1000.0, 64.0, 1000.0);
            assertTrue(wilderness.isEmpty());

            // In wilderness, no zone sets any flag to false, so isFlagFalse is FALSE and isFlagAllowed is TRUE
            assertFalse(manager.isFlagFalse(1000.0, 64.0, 1000.0, ZoneFlags.PVP));
            assertTrue(manager.isFlagAllowed(1000.0, 64.0, 1000.0, ZoneFlags.PVP));
            assertFalse(manager.isFlagFalse(1000.0, 64.0, 1000.0, ZoneFlags.BUILDING));
            assertTrue(manager.isFlagAllowed(1000.0, 64.0, 1000.0, ZoneFlags.BUILDING));
        }

        @Test
        @DisplayName("Test higher priority zone overrides lower priority zone rules")
        void testPriorityOverride(@TempDir Path tempDir) {
            Path testFile = tempDir.resolve("candy_zones_override.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(testFile);

            // Safezone (priority 10) inside Wilderness: pvp = false
            Zone safezone = new Zone("safezone", "Safezone", new CircleZone(0.0, 0.0, 100.0))
                    .withPriority(10);
            safezone.setFlag(ZoneFlags.PVP, false);

            // Arena (priority 20) inside the Safezone: pvp = true
            Zone arena = new Zone("arena", "PvP Arena", new CircleZone(0.0, 0.0, 20.0))
                    .withPriority(20);
            arena.setFlag(ZoneFlags.PVP, true);

            manager.addZone(safezone);
            manager.addZone(arena);

            // Inside arena: (0, 0, 0) is inside both safezone and arena.
            // Arena has priority 20 (higher than safezone's 10).
            // Arena sets pvp = true, so isFlagFalse must be FALSE and isFlagAllowed must be TRUE!
            assertFalse(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.PVP));
            assertTrue(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.PVP));

            // Outside arena but inside safezone: (50, 0, 50) -> dx^2 + dz^2 = 5000 <= 10000 (safezone), > 400 (outside arena)
            assertTrue(manager.isFlagFalse(50.0, 64.0, 50.0, ZoneFlags.PVP));
            assertFalse(manager.isFlagAllowed(50.0, 64.0, 50.0, ZoneFlags.PVP));
        }
    }
}
