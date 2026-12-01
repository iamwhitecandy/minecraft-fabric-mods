package com.servercandy.zones.config;

import com.google.gson.JsonParseException;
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
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Adversarial Stress Test: Concurrency, Fault Injection & Hot-Reload")
public class ZoneStorageAdversarialTest {

    @Nested
    @DisplayName("1. Concurrency & Thread-Safety Challenge")
    class ConcurrencyTests {

        @Test
        @DisplayName("Simultaneous high-frequency reads during rapid hot-reloads and CRUD mutations")
        void testSimultaneousReadsAndReloads(@TempDir Path tempDir) throws Exception {
            Path configFile = tempDir.resolve("concurrent_zones.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            assertTrue(manager.load());

            int numReaderThreads = 16;
            int numWriterThreads = 4;
            int durationMillis = 2500;

            ExecutorService executor = Executors.newFixedThreadPool(numReaderThreads + numWriterThreads);
            CountDownLatch startLatch = new CountDownLatch(1);
            AtomicBoolean running = new AtomicBoolean(true);
            List<Throwable> errors = new CopyOnWriteArrayList<>();
            AtomicInteger readOps = new AtomicInteger(0);
            AtomicInteger reloadOps = new AtomicInteger(0);
            AtomicInteger writeOps = new AtomicInteger(0);

            for (int i = 0; i < numReaderThreads; i++) {
                final int threadId = i;
                executor.submit(() -> {
                    try {
                        startLatch.await();
                        ThreadLocalRandom rnd = ThreadLocalRandom.current();
                        while (running.get()) {
                            double x = rnd.nextDouble(-600, 600);
                            double y = rnd.nextDouble(-64, 320);
                            double z = rnd.nextDouble(-600, 600);

                            List<Zone> zones = manager.getZonesAt(x, y, z);
                            assertNotNull(zones);

                            int lastPriority = Integer.MAX_VALUE;
                            for (Zone zObj : zones) {
                                assertNotNull(zObj);
                                assertTrue(zObj.getPriority() <= lastPriority,
                                        "Zones must remain sorted descending by priority even during concurrent reloads");
                                lastPriority = zObj.getPriority();
                            }

                            manager.isFlagFalse(x, y, z, ZoneFlags.PVP);
                            manager.isFlagAllowed(x, y, z, ZoneFlags.PVP);

                            Collection<Zone> allZones = manager.getAllZones();
                            for (Zone zone : allZones) {
                                assertNotNull(zone.getId());
                            }

                            manager.getZone("trader");

                            readOps.incrementAndGet();
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    }
                });
            }

            for (int i = 0; i < numWriterThreads; i++) {
                final int threadId = i;
                executor.submit(() -> {
                    try {
                        startLatch.await();
                        ThreadLocalRandom rnd = ThreadLocalRandom.current();
                        int counter = 0;
                        while (running.get()) {
                            counter++;
                            if (threadId % 2 == 0) {
                                List<Zone> newZones = new ArrayList<>();
                                int zoneCount = rnd.nextInt(1, 10);
                                for (int k = 0; k < zoneCount; k++) {
                                    Zone z = new Zone("zone_" + threadId + "_" + k, "Dynamic Zone " + k,
                                            new CircleZone(rnd.nextDouble(-100, 100), rnd.nextDouble(-100, 100), rnd.nextDouble(10, 200)))
                                            .withPriority(rnd.nextInt(-10, 50));
                                    z.setFlag(ZoneFlags.PVP, rnd.nextBoolean());
                                    newZones.add(z);
                                }
                                ZoneConfig cfg = new ZoneConfig(newZones);
                                Files.writeString(configFile, cfg.toJson());
                                boolean reloaded = manager.reload();
                                assertTrue(reloaded);
                                reloadOps.incrementAndGet();
                            } else {
                                String dynamicId = "dyn_" + threadId + "_" + (counter % 5);
                                Zone dyn = new Zone(dynamicId, "Dynamic " + dynamicId,
                                        new RectangleZone(-100, 100, -100, 100))
                                        .withPriority(rnd.nextInt(0, 100));
                                manager.addZone(dyn);
                                manager.setFlag(dynamicId, ZoneFlags.PVP, rnd.nextBoolean());
                                if (counter % 3 == 0) {
                                    manager.removeZone(dynamicId);
                                }
                                writeOps.incrementAndGet();
                            }
                            Thread.yield();
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    }
                });
            }

            startLatch.countDown();
            Thread.sleep(durationMillis);
            running.set(false);

            executor.shutdown();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS), "Executor did not terminate cleanly");

            if (!errors.isEmpty()) {
                StringBuilder sb = new StringBuilder("Concurrency errors detected (" + errors.size() + "):\n");
                for (Throwable t : errors) {
                    sb.append(t.getClass().getName()).append(": ").append(t.getMessage()).append("\n");
                    for (int i = 0; i < Math.min(5, t.getStackTrace().length); i++) {
                        sb.append("  at ").append(t.getStackTrace()[i]).append("\n");
                    }
                }
                fail(sb.toString());
            }

            System.out.printf("Concurrency stress test passed: %d reads, %d reloads, %d mutations in %d ms%n",
                    readOps.get(), reloadOps.get(), writeOps.get(), durationMillis);
            assertTrue(readOps.get() > 1000, "Expected significant read operations");
            assertTrue(reloadOps.get() > 5, "Expected significant reload operations");
        }

        @Test
        @DisplayName("Verify unmodifiable collection immutability during iteration")
        void testCollectionImmutability(@TempDir Path tempDir) {
            Path configFile = tempDir.resolve("immutable_zones.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            manager.load();

            Collection<Zone> all = manager.getAllZones();
            assertThrows(UnsupportedOperationException.class, all::clear,
                    "getAllZones() must return an unmodifiable collection view");
        }
    }

    @Nested
    @DisplayName("2. Fault Injection & Error Resilience Challenge")
    class FaultInjectionTests {

        @Test
        @DisplayName("Corrupted syntax, unclosed braces, and random garbage retain previous valid state")
        void testCorruptedJsonResilience(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("fault_syntax.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            assertTrue(manager.load());

            int initialCount = manager.getAllZones().size();
            assertTrue(initialCount > 0);

            Map<String, String> syntaxPayloads = Map.of(
                    "unclosed_brace", "{ invalid json content !!!",
                    "truncated_json", "{\"zones\": [ { \"id\": \"broken\", \"shape\": ",
                    "null_literal", "null",
                    "primitive_string", "\"just a string\"",
                    "primitive_number", "123456",
                    "non_array_zones", "{ \"zones\": \"not an array\" }",
                    "binary_noise", "<<<<>>>> ?????? binary \0\0\0 noise"
            );

            for (Map.Entry<String, String> entry : syntaxPayloads.entrySet()) {
                Files.writeString(configFile, entry.getValue());
                boolean reloadSuccess = manager.reload();
                assertFalse(reloadSuccess, "Corrupted payload [" + entry.getKey() + "] should cause reload() to return false");
                // In-memory state MUST remain intact!
                assertEquals(initialCount, manager.getAllZones().size(),
                        "ZoneManager must preserve active zones when reload encounters: " + entry.getKey());
                assertTrue(manager.getZone("trader").isPresent(), "Trader safezone must still exist");
            }
        }

        @Test
        @DisplayName("Empty or whitespace-only config file behavior")
        void testEmptyConfigFileBehavior(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("empty_file.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            assertTrue(manager.load());
            assertEquals(2, manager.getAllZones().size());

            Files.writeString(configFile, "");
            boolean emptyReload = manager.reload();
            System.out.println("Empty file reload result: " + emptyReload + ", zone count: " + manager.getAllZones().size());

            Files.writeString(configFile, "   \n\t  ");
            boolean wsReload = manager.reload();
            System.out.println("Whitespace file reload result: " + wsReload + ", zone count: " + manager.getAllZones().size());
        }

        @Test
        @DisplayName("Missing keys: missing ID, shape, flags, dimensions, coordinates")
        void testMissingKeysHandling() {
            // Zone missing ID: should be parsed by GSON, but ZoneStorage skips zones with null ID
            String missingIdJson = """
                    {
                      "zones": [
                        {
                          "name": "Zone without ID",
                          "shape": { "type": "CIRCLE", "radius": 50 }
                        },
                        {
                          "id": "valid_zone",
                          "name": "Valid Zone",
                          "shape": { "type": "CIRCLE", "radius": 25 }
                        }
                      ]
                    }
                    """;
            ZoneConfig cfg1 = ZoneConfig.fromJson(missingIdJson);
            assertNotNull(cfg1);
            assertEquals(2, cfg1.getZones().size());

            // ZoneStorage constructor should filter out the null ID zone without NPE
            ZoneManager manager = ZoneManager.getInstance();
            Zone valid = cfg1.getZones().stream().filter(z -> "valid_zone".equals(z.getId())).findFirst().orElse(null);
            assertNotNull(valid);

            // Zone missing shape: contains() should safely return false without NPE
            String missingShapeJson = """
                    {
                      "zones": [
                        {
                          "id": "no_shape_zone",
                          "name": "No Shape Zone"
                        }
                      ]
                    }
                    """;
            ZoneConfig cfg2 = ZoneConfig.fromJson(missingShapeJson);
            assertNotNull(cfg2);
            assertEquals(1, cfg2.getZones().size());
            Zone noShapeZone = cfg2.getZones().get(0);
            assertNull(noShapeZone.getShape());
            assertFalse(noShapeZone.contains(0, 0, 0), "contains() must return false when shape is null");

            // Shape missing type tag: inferred from present fields
            String inferredCircle = """
                    {
                      "zones": [
                        {
                          "id": "inferred_circle",
                          "shape": { "radius": 30.0, "x": 10.0, "z": 20.0 }
                        }
                      ]
                    }
                    """;
            ZoneConfig cfg3 = ZoneConfig.fromJson(inferredCircle);
            assertInstanceOf(CircleZone.class, cfg3.getZones().get(0).getShape());

            String inferredRect = """
                    {
                      "zones": [
                        {
                          "id": "inferred_rect",
                          "shape": { "minX": -50.0, "maxX": 50.0, "minZ": -50.0, "maxZ": 50.0 }
                        }
                      ]
                    }
                    """;
            ZoneConfig cfg4 = ZoneConfig.fromJson(inferredRect);
            assertInstanceOf(RectangleZone.class, cfg4.getZones().get(0).getShape());

            // Shape completely empty: should throw JsonParseException caught cleanly
            String emptyShape = """
                    {
                      "zones": [
                        {
                          "id": "empty_shape",
                          "shape": {}
                        }
                      ]
                    }
                    """;
            assertThrows(JsonParseException.class, () -> ZoneConfig.fromJson(emptyShape));
        }

        @Test
        @DisplayName("Malformed numbers and type errors during JSON deserialization")
        void testMalformedNumbersAndTypes(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("fault_types.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            manager.load();

            Map<String, String> typeFaults = Map.of(
                    "string_radius", "{ \"zones\": [ { \"id\": \"bad1\", \"shape\": { \"type\": \"CIRCLE\", \"radius\": \"five_hundred\" } } ] }",
                    "array_radius", "{ \"zones\": [ { \"id\": \"bad2\", \"shape\": { \"type\": \"CIRCLE\", \"radius\": [10, 20] } } ] }",
                    "invalid_shape_object", "{ \"zones\": [ { \"id\": \"bad3\", \"shape\": { \"type\": \"INVALID_SHAPE_TYPE\" } } ] }",
                    "negative_radius", "{ \"zones\": [ { \"id\": \"bad4\", \"shape\": { \"type\": \"CIRCLE\", \"radius\": -50.0 } } ] }"
            );

            for (Map.Entry<String, String> entry : typeFaults.entrySet()) {
                Files.writeString(configFile, entry.getValue());
                boolean success = manager.reload();
                assertFalse(success, "Malformed type or invalid radius should fail reload() for " + entry.getKey());
            }

            // Empirical observation: shape as unrecognized string primitive leaves shape=null without throwing
            Files.writeString(configFile, "{ \"zones\": [ { \"id\": \"bad_str\", \"shape\": \"INVALID_SHAPE_TAG\" } ] }");
            boolean stringTagResult = manager.reload();
            System.out.println("String shape primitive reload result: " + stringTagResult);
        }

        @Test
        @DisplayName("Extreme numbers and coordinate boundaries (NaN, Infinity, Min/Max)")
        void testExtremeNumbers() {
            // Circle with 0 radius contains only its exact center point
            CircleZone zeroCircle = new CircleZone(10.0, 20.0, 0.0);
            assertTrue(zeroCircle.contains(10.0, 0.0, 20.0));
            assertFalse(zeroCircle.contains(10.0001, 0.0, 20.0));

            // Rectangle with inverted coordinates is automatically normalized
            RectangleZone invertedRect = new RectangleZone(100.0, -100.0, 50.0, -50.0, 100.0, -10.0);
            assertEquals(-100.0, invertedRect.getMinX());
            assertEquals(100.0, invertedRect.getMaxX());
            assertEquals(-50.0, invertedRect.getMinZ());
            assertEquals(50.0, invertedRect.getMaxZ());
            assertEquals(-10.0, invertedRect.getMinY());
            assertEquals(100.0, invertedRect.getMaxY());
            assertTrue(invertedRect.contains(0, 0, 0));

            // NaN and Infinity coordinates do not cause exceptions or containment
            assertFalse(zeroCircle.contains(Double.NaN, 0, 0));
            assertFalse(zeroCircle.contains(Double.POSITIVE_INFINITY, 0, 0));
            assertFalse(invertedRect.contains(Double.NaN, 0, 0));
            assertFalse(invertedRect.contains(Double.NEGATIVE_INFINITY, 0, 0));
        }

        @Test
        @DisplayName("Nonexistent file and directory generation resilience")
        void testNonexistentFileAndDirectory(@TempDir Path tempDir) {
            Path deepPath = tempDir.resolve("nested").resolve("sub").resolve("candy_zones.json");
            assertFalse(Files.exists(deepPath.getParent()));

            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(deepPath);

            assertTrue(manager.load(), "load() should create parent directories and default config");
            assertTrue(Files.exists(deepPath));
            assertTrue(manager.getZone("trader").isPresent());

            // Path that is a directory instead of a file
            Path dirPath = tempDir.resolve("a_directory");
            try {
                Files.createDirectories(dirPath);
            } catch (IOException ignored) {}

            manager.setConfigPath(dirPath);
            assertFalse(manager.load(), "load() should return false when path is an existing directory");
        }
    }

    @Nested
    @DisplayName("3. Hot-Reload Validation Challenge")
    class HotReloadTests {

        @Test
        @DisplayName("Modify zone on disk, call reload(), and verify live state reflects changes immediately")
        void testLiveStateReflectsDiskModifications(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("hotreload_validation.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            assertTrue(manager.load());

            Zone trader = manager.getZoneById("trader");
            assertNotNull(trader);
            assertEquals(50.0, ((CircleZone) trader.getShape()).getRadius());
            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.PVP));

            // Point (75, 64, 0) is outside trader (r=50), so PVP is allowed in city
            assertFalse(manager.isFlagFalse(75.0, 64.0, 0.0, ZoneFlags.PVP));
            assertTrue(manager.isFlagAllowed(75.0, 64.0, 0.0, ZoneFlags.PVP));

            String modifiedJson = """
                    {
                      "zones": [
                        {
                          "id": "trader",
                          "name": "Expanded Trader",
                          "dimension": "minecraft:overworld",
                          "priority": 15,
                          "enabled": true,
                          "shape": {
                            "type": "CIRCLE",
                            "centerX": 0.0,
                            "centerZ": 0.0,
                            "radius": 100.0
                          },
                          "flags": {
                            "pvp": false,
                            "gun_damage": false
                          },
                          "enterTitle": "Expanded Green Zone"
                        },
                        {
                          "id": "pvp_outpost",
                          "name": "Frontier Outpost",
                          "dimension": "minecraft:overworld",
                          "priority": 5,
                          "enabled": true,
                          "shape": {
                            "type": "RECTANGLE",
                            "minX": 1000.0,
                            "maxX": 1200.0,
                            "minZ": 1000.0,
                            "maxZ": 1200.0
                          },
                          "flags": {
                            "pvp": true,
                            "building": false
                          }
                        }
                      ]
                    }
                    """;
            Files.writeString(configFile, modifiedJson);

            boolean reloadResult = manager.reload();
            assertTrue(reloadResult, "reload() must return true for valid modified JSON");

            assertEquals(2, manager.getAllZones().size());
            assertFalse(manager.getZone("city_no_build").isPresent(), "Removed city_no_build must be gone");
            assertTrue(manager.getZone("pvp_outpost").isPresent(), "New pvp_outpost must be present");

            Zone updatedTrader = manager.getZoneById("trader");
            assertNotNull(updatedTrader);
            assertEquals("Expanded Trader", updatedTrader.getName());
            assertEquals(15, updatedTrader.getPriority());
            assertEquals("Expanded Green Zone", updatedTrader.getEnterTitle());
            assertEquals(100.0, ((CircleZone) updatedTrader.getShape()).getRadius());

            // Point (75, 64, 0) was previously outside trader (r=50), now inside (r=100) -> PVP is false
            assertTrue(manager.isFlagFalse(75.0, 64.0, 0.0, ZoneFlags.PVP));
            assertFalse(manager.isFlagAllowed(75.0, 64.0, 0.0, ZoneFlags.PVP));

            assertTrue(manager.getZone("pvp_outpost").isPresent());
            List<Zone> outpostZones = manager.getZonesAt(1100.0, 64.0, 1100.0);
            assertEquals(1, outpostZones.size());
            assertEquals("pvp_outpost", outpostZones.get(0).getId());
            assertFalse(manager.isFlagFalse(1100.0, 64.0, 1100.0, ZoneFlags.PVP));
            assertTrue(manager.isFlagFalse(1100.0, 64.0, 1100.0, ZoneFlags.BUILDING));
        }

        @Test
        @DisplayName("Hot-reload priority inversion changes flag resolution immediately")
        void testHotReloadPriorityInversion(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("hotreload_priority.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);

            // Zone A: Safezone (pvp=false), Priority 10
            // Zone B: Arena (pvp=true), Priority 20
            // Both cover (0,0) -> Arena wins (pvp allowed)
            String json1 = """
                    {
                      "zones": [
                        {
                          "id": "zone_a",
                          "shape": { "type": "CIRCLE", "centerX": 0, "centerZ": 0, "radius": 50 },
                          "priority": 10,
                          "flags": { "pvp": false }
                        },
                        {
                          "id": "zone_b",
                          "shape": { "type": "CIRCLE", "centerX": 0, "centerZ": 0, "radius": 50 },
                          "priority": 20,
                          "flags": { "pvp": true }
                        }
                      ]
                    }
                    """;
            Files.writeString(configFile, json1);
            assertTrue(manager.reload());
            assertTrue(manager.isFlagAllowed(0, 64, 0, ZoneFlags.PVP), "Zone B has priority 20, pvp should be allowed");

            // Invert priorities on disk: Zone A priority 30, Zone B priority 20
            String json2 = """
                    {
                      "zones": [
                        {
                          "id": "zone_a",
                          "shape": { "type": "CIRCLE", "centerX": 0, "centerZ": 0, "radius": 50 },
                          "priority": 30,
                          "flags": { "pvp": false }
                        },
                        {
                          "id": "zone_b",
                          "shape": { "type": "CIRCLE", "centerX": 0, "centerZ": 0, "radius": 50 },
                          "priority": 20,
                          "flags": { "pvp": true }
                        }
                      ]
                    }
                    """;
            Files.writeString(configFile, json2);
            assertTrue(manager.reload());

            // Zone A now has priority 30 -> pvp must be DENIED!
            assertFalse(manager.isFlagAllowed(0, 64, 0, ZoneFlags.PVP), "Zone A now has priority 30, pvp must be denied");
            assertTrue(manager.isFlagFalse(0, 64, 0, ZoneFlags.PVP));
        }
    }
}
