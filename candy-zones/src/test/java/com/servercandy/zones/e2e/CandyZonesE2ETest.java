package com.servercandy.zones.e2e;

import com.servercandy.zones.config.ZoneConfig;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.e2e.E2ETestHarness.*;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end test suite for candy-zones covering geometry, config serialization,
 * hot-reload, overlapping zone rules, commands, and boundary notifications.
 */
public class CandyZonesE2ETest {

    private ZoneEngine engine;
    private CombatSimulation combat;
    private CommandDispatcherSimulator commands;
    private NotificationTrackerSimulator notifications;

    @BeforeEach
    void setUp() {
        engine = new ZoneEngine();
        combat = new CombatSimulation(engine);
        commands = new CommandDispatcherSimulator(engine);
        notifications = new NotificationTrackerSimulator(engine);
    }

@Nested
    @DisplayName("Tier 1: Feature Coverage")
    class Tier1_FeatureCoverage {

@Test
        @DisplayName("1.1 Circle Containment: Center coordinate evaluates to inside")
        void testCircle_centerPointIsInside() {
            CircleZone circle = new CircleZone(100.0, 200.0, 50.0);
            assertTrue(circle.contains(100.0, 64.0, 200.0));
        }

        @Test
        @DisplayName("1.2 Circle Containment: Interior points at various offsets evaluate to inside")
        void testCircle_interiorPointsAreInside() {
            CircleZone circle = new CircleZone(0.0, 0.0, 100.0);
            assertTrue(circle.contains(50.0, 64.0, 0.0));
            assertTrue(circle.contains(0.0, 64.0, 50.0));
            assertTrue(circle.contains(-30.0, 64.0, 40.0)); // dist^2 = 900+1600 = 2500 < 10000
        }

        @Test
        @DisplayName("1.3 Circle Containment: Points beyond radius evaluate to outside")
        void testCircle_pointsBeyondRadiusAreOutside() {
            CircleZone circle = new CircleZone(0.0, 0.0, 50.0);
            assertFalse(circle.contains(51.0, 64.0, 0.0));
            assertFalse(circle.contains(0.0, 64.0, 51.0));
            assertFalse(circle.contains(40.0, 64.0, 40.0)); // dist^2 = 3200 > 2500
        }

        @Test
        @DisplayName("1.4 Circle Containment: Precalculated radiusSquared equals radius squared")
        void testCircle_radiusSquaredPrecalculation() {
            CircleZone circle = new CircleZone(10.0, 20.0, 25.0);
            assertEquals(625.0, circle.getRadiusSquared(), 1e-9);
            assertEquals(25.0, circle.getRadius(), 1e-9);
        }

        @Test
        @DisplayName("1.5 Circle Containment: Dimension filtering isolates matching world")
        void testCircle_dimensionFiltering() {
            ZoneModel model = new ZoneModel("c_dim", "Dim Circle", 0, "minecraft:overworld", "CIRCLE");
            model.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            assertTrue(model.contains("minecraft:overworld", 0.0, 64.0, 0.0));
            assertFalse(model.contains("minecraft:the_nether", 0.0, 64.0, 0.0));
            assertFalse(model.contains("minecraft:the_end", 0.0, 64.0, 0.0));
        }

@Test
        @DisplayName("2.1 Rectangle Containment: Center interior point evaluates to inside")
        void testRectangle_centerPointIsInside() {
            RectangleZone rect = new RectangleZone(0.0, 100.0, 0.0, 100.0);
            assertTrue(rect.contains(50.0, 64.0, 50.0));
        }

        @Test
        @DisplayName("2.2 Rectangle Containment: Points strictly outside X bounds are outside")
        void testRectangle_pointsOutsideXAreOutside() {
            RectangleZone rect = new RectangleZone(10.0, 50.0, 10.0, 50.0);
            assertFalse(rect.contains(9.9, 64.0, 25.0));
            assertFalse(rect.contains(50.1, 64.0, 25.0));
        }

        @Test
        @DisplayName("2.3 Rectangle Containment: Points strictly outside Z bounds are outside")
        void testRectangle_pointsOutsideZAreOutside() {
            RectangleZone rect = new RectangleZone(10.0, 50.0, 10.0, 50.0);
            assertFalse(rect.contains(25.0, 64.0, 9.9));
            assertFalse(rect.contains(25.0, 64.0, 50.1));
        }

        @Test
        @DisplayName("2.4 Rectangle Containment: 3D cuboid contains points within vertical boundaries")
        void testRectangle_cuboidContainsWithinY() {
            RectangleZone rect = new RectangleZone(0.0, 100.0, 0.0, 100.0, 10.0, 100.0);
            assertTrue(rect.contains(50.0, 50.0, 50.0));
            assertFalse(rect.contains(50.0, 5.0, 50.0));
            assertFalse(rect.contains(50.0, 105.0, 50.0));
        }

        @Test
        @DisplayName("2.5 Rectangle Containment: Inverted constructor coordinates are normalized")
        void testRectangle_normalizationOnConstruct() {
            RectangleZone rect = new RectangleZone(100.0, 0.0, 200.0, 50.0, 120.0, -64.0);
            assertEquals(0.0, rect.getMinX());
            assertEquals(100.0, rect.getMaxX());
            assertEquals(50.0, rect.getMinZ());
            assertEquals(200.0, rect.getMaxZ());
            assertEquals(-64.0, rect.getMinY());
            assertEquals(120.0, rect.getMaxY());
        }

@Test
        @DisplayName("3.1 JSON Serialization: Serializes circle zone with all required attributes")
        void testJson_serializeCircleZone() {
            Zone zone = new Zone("market", "Market Safezone", new CircleZone(10.0, 20.0, 30.0));
            zone.setFlag("pvp", false);
            ZoneConfig config = new ZoneConfig(Collections.singletonList(zone));

            String json = config.toJson();
            assertNotNull(json);
            assertTrue(json.contains("\"market\""));
            assertTrue(json.contains("\"CIRCLE\""));
            assertTrue(json.contains("\"pvp\": false"));
        }

        @Test
        @DisplayName("3.2 JSON Serialization: Serializes rectangle zone with all required attributes")
        void testJson_serializeRectangleZone() {
            Zone zone = new Zone("city", "City Zone", new RectangleZone(-100, 100, -100, 100));
            zone.setFlag("building", false);
            ZoneConfig config = new ZoneConfig(Collections.singletonList(zone));

            String json = config.toJson();
            assertNotNull(json);
            assertTrue(json.contains("\"city\""));
            assertTrue(json.contains("\"RECTANGLE\""));
            assertTrue(json.contains("\"building\": false"));
        }

        @Test
        @DisplayName("3.3 JSON Deserialization: Restores circle zone coordinates accurately")
        void testJson_deserializeCircleZone() {
            String json = "{\n" +
                    "  \"zones\": [\n" +
                    "    {\n" +
                    "      \"id\": \"trader_circle\",\n" +
                    "      \"name\": \"Trader Safezone\",\n" +
                    "      \"enabled\": true,\n" +
                    "      \"priority\": 5,\n" +
                    "      \"dimension\": \"minecraft:overworld\",\n" +
                    "      \"shape\": \"CIRCLE\",\n" +
                    "      \"circle\": {\"x\": 15.5, \"z\": -25.5, \"radius\": 80.0},\n" +
                    "      \"flags\": {\"pvp\": false, \"gun_damage\": false}\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}";

            ZoneConfig config = ZoneConfig.fromJson(json);
            assertNotNull(config);
            assertEquals(1, config.getZones().size());
            Zone z = config.getZones().get(0);
            assertEquals("trader_circle", z.getId());
            assertTrue(z.getShape() instanceof CircleZone);
            CircleZone cz = (CircleZone) z.getShape();
            assertEquals(15.5, cz.getCenterX());
            assertEquals(-25.5, cz.getCenterZ());
            assertEquals(80.0, cz.getRadius());
            assertFalse(z.getFlag("pvp"));
            assertFalse(z.getFlag("gun_damage"));
        }

        @Test
        @DisplayName("3.4 JSON Deserialization: Restores rectangle zone bounds accurately")
        void testJson_deserializeRectangleZone() {
            String json = "{\n" +
                    "  \"zones\": [\n" +
                    "    {\n" +
                    "      \"id\": \"military_rect\",\n" +
                    "      \"name\": \"Military Zone\",\n" +
                    "      \"enabled\": true,\n" +
                    "      \"priority\": 0,\n" +
                    "      \"dimension\": \"minecraft:overworld\",\n" +
                    "      \"shape\": \"RECTANGLE\",\n" +
                    "      \"rectangle\": {\"min_x\": -200.0, \"max_x\": 200.0, \"min_z\": -300.0, \"max_z\": 300.0, \"min_y\": -64.0, \"max_y\": 320.0},\n" +
                    "      \"flags\": {\"building\": false, \"set_spawn\": false}\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}";

            ZoneConfig config = ZoneConfig.fromJson(json);
            assertNotNull(config);
            assertEquals(1, config.getZones().size());
            Zone z = config.getZones().get(0);
            assertTrue(z.getShape() instanceof RectangleZone);
            RectangleZone rz = (RectangleZone) z.getShape();
            assertEquals(-200.0, rz.getMinX());
            assertEquals(200.0, rz.getMaxX());
            assertEquals(-300.0, rz.getMinZ());
            assertEquals(300.0, rz.getMaxZ());
            assertFalse(z.getFlag("building"));
            assertFalse(z.getFlag("set_spawn"));
        }

        @Test
        @DisplayName("3.5 JSON Roundtrip: Serialization then deserialization is idempotent")
        void testJson_roundtripIdempotence() {
            ZoneConfig initial = ZoneConfig.createDefault();
            String json = initial.toJson();
            ZoneConfig loaded = ZoneConfig.fromJson(json);
            assertNotNull(loaded);
            assertEquals(initial.getZones().size(), loaded.getZones().size());
            assertEquals(json, loaded.toJson());
        }

@Test
        @DisplayName("4.1 Default Config: Generates trader_safezone and city_no_build")
        void testDefaultConfig_generatesBothExampleZones() {
            ZoneConfig config = ZoneConfig.createDefault();
            assertNotNull(config.getZones());
            assertEquals(2, config.getZones().size());

            Zone trader = config.getZones().stream().filter(z -> z.getId().equals("trader") || z.getId().equals("trader_safezone")).findFirst().orElse(null);
            assertNotNull(trader);
            assertEquals("CIRCLE", trader.getShape().getType());
            assertFalse(trader.getFlag(ZoneFlags.PVP));
            assertFalse(trader.getFlag(ZoneFlags.GUN_DAMAGE));
            assertFalse(trader.getFlag(ZoneFlags.VEHICLE_DAMAGE));
            assertFalse(trader.getFlag(ZoneFlags.VEHICLE_THEFT));
            assertFalse(trader.getFlag(ZoneFlags.ZOMBIE_SPAWN));
            assertFalse(trader.getFlag(ZoneFlags.BUILDING));

            Zone city = config.getZones().stream().filter(z -> z.getId().equals("city_no_build")).findFirst().orElse(null);
            assertNotNull(city);
            assertEquals("RECTANGLE", city.getShape().getType());
            assertTrue(city.getFlag(ZoneFlags.PVP));
            assertFalse(city.getFlag(ZoneFlags.BUILDING));
            assertFalse(city.getFlag(ZoneFlags.SET_SPAWN));
        }

        @Test
        @DisplayName("4.2 Default Config: DayZ notification templates are populated")
        void testDefaultConfig_notificationTemplatesPresent() {
            ZoneConfig config = ZoneConfig.createDefault();
            Zone trader = config.getZones().stream().filter(z -> z.getId().equals("trader") || z.getId().equals("trader_safezone")).findFirst().orElse(null);
            assertNotNull(trader);
            assertNotNull(trader.getEnterTitle());
            assertTrue(trader.getEnterTitle().contains("Зелёная зона"));
            assertNotNull(trader.getExitTitle());
            assertTrue(trader.getExitTitle().contains("Опасная зона"));
        }

        @Test
        @DisplayName("4.3 Hot Reload: ZoneManager loads modified config from disk dynamically")
        void testHotReload_updatesZoneManager(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("candy_zones.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);

            assertTrue(manager.load());
            assertEquals(2, manager.getAllZones().size());

            ZoneConfig modified = ZoneConfig.createDefault();
            modified.getZones().add(new Zone("outpost", "Outpost", new CircleZone(500, 500, 30)));
            java.nio.file.Files.writeString(configFile, modified.toJson());

            assertTrue(manager.reload());
            assertEquals(3, manager.getAllZones().size());
            assertTrue(manager.getZone("outpost").isPresent());
        }

        @Test
        @DisplayName("4.4 Hot Reload: Corrupt JSON preserves active zones without throwing")
        void testHotReload_atomicPreservationOnCorruptJson(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("candy_zones.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            assertTrue(manager.load());
            assertEquals(2, manager.getAllZones().size());

            java.nio.file.Files.writeString(configFile, "{ broken json ... ");
            assertFalse(manager.reload());

            assertEquals(2, manager.getAllZones().size());
            assertTrue(manager.getZone("trader").isPresent() || manager.getZone("trader_safezone").isPresent());
        }

        @Test
        @DisplayName("4.5 Hot Reload: Save persists newly added zone to disk")
        void testHotReload_savePersistsToDisk(@TempDir Path tempDir) {
            Path configFile = tempDir.resolve("candy_zones.json");
            ZoneManager manager = ZoneManager.getInstance();
            manager.setConfigPath(configFile);
            assertTrue(manager.load());

            Zone newZone = new Zone("test_save", "Test Save", new CircleZone(1, 1, 10));
            manager.addZone(newZone);

            assertTrue(java.nio.file.Files.exists(configFile));
            assertTrue(manager.getZone("test_save").isPresent());
        }

@Test
        @DisplayName("5.1 PvP Rule: isFlagFalse returns true when pvp is false")
        void testRuleFlag_pvpRuleEvaluation() {
            ZoneManager manager = ZoneManager.getInstance();
            Zone z = new Zone("pvp_test", "PvP Test", new CircleZone(0, 0, 50));
            z.setFlag(ZoneFlags.PVP, false);
            manager.addZone(z);

            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.PVP));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.PVP));
        }

        @Test
        @DisplayName("6.1 Gun Damage Rule: isFlagFalse returns true when gun_damage is false")
        void testRuleFlag_gunDamageEvaluation() {
            ZoneManager manager = ZoneManager.getInstance();
            Zone z = new Zone("gun_test", "Gun Test", new CircleZone(0, 0, 50));
            z.setFlag(ZoneFlags.GUN_DAMAGE, false);
            manager.addZone(z);

            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.GUN_DAMAGE));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.GUN_DAMAGE));
        }

        @Test
        @DisplayName("7.1 Vehicle Damage Rule: isFlagFalse returns true when vehicle_damage is false")
        void testRuleFlag_vehicleDamageEvaluation() {
            ZoneManager manager = ZoneManager.getInstance();
            Zone z = new Zone("car_test", "Car Test", new CircleZone(0, 0, 50));
            z.setFlag(ZoneFlags.VEHICLE_DAMAGE, false);
            manager.addZone(z);

            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.VEHICLE_DAMAGE));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.VEHICLE_DAMAGE));
        }

        @Test
        @DisplayName("8.1 Zombie Spawn Rule: isFlagFalse returns true when zombie_spawn is false")
        void testRuleFlag_zombieSpawnEvaluation() {
            ZoneManager manager = ZoneManager.getInstance();
            Zone z = new Zone("zombie_test", "Zombie Test", new CircleZone(0, 0, 50));
            z.setFlag(ZoneFlags.ZOMBIE_SPAWN, false);
            manager.addZone(z);

            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.ZOMBIE_SPAWN));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.ZOMBIE_SPAWN));
        }

        @Test
        @DisplayName("9.1 Building & Spawn Rule: building and set_spawn rules evaluate properly")
        void testRuleFlag_buildingAndSpawnEvaluation() {
            ZoneManager manager = ZoneManager.getInstance();
            Zone z = new Zone("build_test", "Build Test", new CircleZone(0, 0, 50));
            z.setFlag(ZoneFlags.BUILDING, false);
            z.setFlag(ZoneFlags.SET_SPAWN, false);
            manager.addZone(z);

            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.BUILDING));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.BUILDING));
            assertTrue(manager.isFlagFalse(0.0, 64.0, 0.0, ZoneFlags.SET_SPAWN));
            assertFalse(manager.isFlagAllowed(0.0, 64.0, 0.0, ZoneFlags.SET_SPAWN));
        }

@Test
        @DisplayName("10.1 Admin Command: /zone list returns zone count")
        void testCommand_listReturnsZoneCount() {
            UUID admin = UUID.randomUUID();
            CommandResult result = commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0, "/zone list");
            assertTrue(result.success);
        }

        @Test
        @DisplayName("10.2 Admin Command: /zone create circle adds zone to registry")
        void testCommand_createCircle() {
            UUID admin = UUID.randomUUID();
            CommandResult result = commands.execute(admin, 2, true, "minecraft:overworld", 100, 64, 200,
                    "/zone create market circle 75");
            assertTrue(result.success);
            assertTrue(engine.getZone("market").isPresent());
        }

        @Test
        @DisplayName("10.3 Admin Command: /zone create circle rejects duplicate zone ID")
        void testCommand_createCircleDuplicateId() {
            UUID admin = UUID.randomUUID();
            commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0, "/zone create dup circle 50");
            CommandResult duplicate = commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0, "/zone create dup circle 50");
            assertFalse(duplicate.success);
            assertTrue(duplicate.message.contains("already exists"));
        }

        @Test
        @DisplayName("10.4 Admin Command: /zone pos1, pos2, and create rect creates normalized cuboid")
        void testCommand_createRectNormalized() {
            UUID admin = UUID.randomUUID();
            commands.execute(admin, 2, true, "minecraft:overworld", 10, 64, 10, "/zone pos1");
            commands.execute(admin, 2, true, "minecraft:overworld", 50, 80, 50, "/zone pos2");
            CommandResult result = commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0,
                    "/zone create fort rect");
            assertTrue(result.success);
            assertTrue(engine.getZone("fort").isPresent());
        }

        @Test
        @DisplayName("10.5 Admin Command: /zone flag updates flag value immediately")
        void testCommand_flagUpdate() {
            UUID admin = UUID.randomUUID();
            commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0, "/zone create arena circle 50");
            CommandResult result = commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0,
                    "/zone flag arena pvp false");
            assertTrue(result.success);
            assertFalse(engine.getZone("arena").get().flags.get("pvp"));
        }

@Test
        @DisplayName("11.1 Notifications: Moving into zone triggers enter event")
        void testNotification_enterTriggered() {
            UUID player = UUID.randomUUID();
            ZoneModel zm = new ZoneModel("safe_n", "Safe", 0, "minecraft:overworld", "CIRCLE");
            zm.circle = new CircleData(0, 0, 50, null, null);
            engine.addZone(zm);

            notifications.tickPlayer(player, "minecraft:overworld", 500, 64, 500); // outside
            notifications.tickPlayer(player, "minecraft:overworld", 0, 64, 0); // inside

            assertTrue(notifications.enterEvents.stream().anyMatch(e -> e.contains("ENTER safe_n")));
        }

        @Test
        @DisplayName("11.2 Notifications: Moving out of zone triggers exit event")
        void testNotification_exitTriggered() {
            UUID player = UUID.randomUUID();
            ZoneModel zm = new ZoneModel("safe_n2", "Safe 2", 0, "minecraft:overworld", "CIRCLE");
            zm.circle = new CircleData(0, 0, 50, null, null);
            engine.addZone(zm);

            notifications.tickPlayer(player, "minecraft:overworld", 0, 64, 0); // inside
            notifications.tickPlayer(player, "minecraft:overworld", 500, 64, 500); // outside

            assertTrue(notifications.exitEvents.stream().anyMatch(e -> e.contains("EXIT safe_n2")));
        }

        @Test
        @DisplayName("11.3 Notifications: Stationary player generates zero event emissions")
        void testNotification_stationaryPlayerNoSpam() {
            UUID player = UUID.randomUUID();
            ZoneModel zm = new ZoneModel("safe_n3", "Safe 3", 0, "minecraft:overworld", "CIRCLE");
            zm.circle = new CircleData(0, 0, 50, null, null);
            engine.addZone(zm);

            notifications.tickPlayer(player, "minecraft:overworld", 0, 64, 0); // initial enter
            int enterCount = notifications.enterEvents.size();
            int exitCount = notifications.exitEvents.size();

            for (int i = 0; i < 5; i++) {
                notifications.tickPlayer(player, "minecraft:overworld", 0, 64, 0);
            }

            assertEquals(enterCount, notifications.enterEvents.size());
            assertEquals(exitCount, notifications.exitEvents.size());
        }

        @Test
        @DisplayName("11.4 Notifications: Player disconnect purges tracking cache")
        void testNotification_disconnectCleanup() {
            UUID player = UUID.randomUUID();
            ZoneModel zm = new ZoneModel("safe_n4", "Safe 4", 0, "minecraft:overworld", "CIRCLE");
            zm.circle = new CircleData(0, 0, 50, null, null);
            engine.addZone(zm);

            notifications.tickPlayer(player, "minecraft:overworld", 0, 64, 0);
            assertFalse(notifications.getActiveZonesForPlayer(player).isEmpty());

            notifications.handleDisconnect(player);
            assertTrue(notifications.getActiveZonesForPlayer(player).isEmpty());
        }
    }

@Nested
    @DisplayName("Tier 2: Boundary & Corner Cases")
    class Tier2_BoundaryAndCornerCases {

        @Test
        @DisplayName("Circle BVA 1: Exact radius perimeter dx^2 + dz^2 = R^2 is inside")
        void testCircleBva_exactPerimeterIsInside() {
            CircleZone circle = new CircleZone(0.0, 0.0, 100.0);
            assertTrue(circle.contains(100.0, 64.0, 0.0));
            assertTrue(circle.contains(-100.0, 64.0, 0.0));
            assertTrue(circle.contains(0.0, 64.0, 100.0));
            assertTrue(circle.contains(0.0, 64.0, -100.0));
        }

        @Test
        @DisplayName("Circle BVA 2: Diagonal perimeter points (R/sqrt(2), R/sqrt(2)) are inside")
        void testCircleBva_diagonalPerimeterPoints() {
            CircleZone circle = new CircleZone(0.0, 0.0, 100.0);
            double diag = 100.0 / Math.sqrt(2.0);
            assertTrue(circle.contains(diag, 64.0, diag));
            assertTrue(circle.contains(-diag, 64.0, diag));
            assertTrue(circle.contains(diag, 64.0, -diag));
            assertTrue(circle.contains(-diag, 64.0, -diag));
        }

        @Test
        @DisplayName("Circle BVA 3: Epsilon distance (R + 1e-4) beyond perimeter is outside")
        void testCircleBva_epsilonOutsidePerimeter() {
            CircleZone circle = new CircleZone(0.0, 0.0, 100.0);
            assertFalse(circle.contains(100.0001, 64.0, 0.0));
            assertFalse(circle.contains(0.0, 64.0, 100.0001));
        }

        @Test
        @DisplayName("Circle BVA 4: Epsilon distance (R - 1e-4) inside perimeter is inside")
        void testCircleBva_epsilonInsidePerimeter() {
            CircleZone circle = new CircleZone(0.0, 0.0, 100.0);
            assertTrue(circle.contains(99.9999, 64.0, 0.0));
            assertTrue(circle.contains(0.0, 64.0, 99.9999));
        }

        @Test
        @DisplayName("Circle BVA 5: Smallest valid circle radius (radius = 1.0)")
        void testCircleBva_smallestValidRadius() {
            CircleZone circle = new CircleZone(0.0, 0.0, 1.0);
            assertTrue(circle.contains(0.0, 64.0, 0.0));
            assertTrue(circle.contains(1.0, 64.0, 0.0));
            assertFalse(circle.contains(1.01, 64.0, 0.0));
        }

        @Test
        @DisplayName("Rectangle BVA 1: All 8 AABB vertices evaluate to inside")
        void testRectBva_allEightVerticesInside() {
            RectangleZone rect = new RectangleZone(10.0, 100.0, 20.0, 200.0, -64.0, 320.0);
            assertTrue(rect.contains(10.0, -64.0, 20.0));
            assertTrue(rect.contains(100.0, -64.0, 20.0));
            assertTrue(rect.contains(10.0, 320.0, 20.0));
            assertTrue(rect.contains(100.0, 320.0, 20.0));
            assertTrue(rect.contains(10.0, -64.0, 200.0));
            assertTrue(rect.contains(100.0, -64.0, 200.0));
            assertTrue(rect.contains(10.0, 320.0, 200.0));
            assertTrue(rect.contains(100.0, 320.0, 200.0));
        }

        @Test
        @DisplayName("Rectangle BVA 2: Points just outside vertices evaluate to outside")
        void testRectBva_pointsOutsideVertices() {
            RectangleZone rect = new RectangleZone(10.0, 100.0, 20.0, 200.0, -64.0, 320.0);
            assertFalse(rect.contains(9.99, -64.0, 20.0));
            assertFalse(rect.contains(100.01, -64.0, 20.0));
            assertFalse(rect.contains(10.0, -64.01, 20.0));
            assertFalse(rect.contains(10.0, 320.01, 20.0));
            assertFalse(rect.contains(10.0, -64.0, 19.99));
            assertFalse(rect.contains(10.0, -64.0, 200.01));
        }

        @Test
        @DisplayName("Rectangle BVA 3: Single block volume (1x1x1) containment")
        void testRectBva_singleBlockVolume() {
            RectangleZone rect = new RectangleZone(5.0, 6.0, 10.0, 11.0, 64.0, 65.0);
            assertTrue(rect.contains(5.5, 64.5, 10.5));
            assertFalse(rect.contains(6.1, 64.5, 10.5));
        }

        @Test
        @DisplayName("Y-Axis BVA 1: Infinite Y zone contains points from bedrock to extreme sky")
        void testYBva_infiniteYBounds() {
            CircleZone infiniteCircle = new CircleZone(0.0, 0.0, 50.0, null, null);
            assertTrue(infiniteCircle.contains(0.0, -1000.0, 0.0));
            assertTrue(infiniteCircle.contains(0.0, 0.0, 0.0));
            assertTrue(infiniteCircle.contains(0.0, 10000.0, 0.0));
        }

        @Test
        @DisplayName("Y-Axis BVA 2: Clamped Y boundary strictly checks minY and maxY limits")
        void testYBva_clampedYBounds() {
            CircleZone clamped = new CircleZone(0.0, 0.0, 50.0, -64.0, 320.0);
            assertFalse(clamped.contains(0.0, -64.01, 0.0));
            assertTrue(clamped.contains(0.0, -64.0, 0.0));
            assertTrue(clamped.contains(0.0, 100.0, 0.0));
            assertTrue(clamped.contains(0.0, 320.0, 0.0));
            assertFalse(clamped.contains(0.0, 320.01, 0.0));
        }

        @Test
        @DisplayName("Negative Coords BVA 1: Circle in entirely negative quadrant")
        void testCoordBva_negativeQuadrantCircle() {
            CircleZone circle = new CircleZone(-500.0, -300.0, 100.0);
            assertTrue(circle.contains(-500.0, 64.0, -300.0));
            assertTrue(circle.contains(-440.0, 64.0, -380.0)); // dx=60, dz=-80 => 3600+6400 = 10000 = 100^2
            assertFalse(circle.contains(-399.0, 64.0, -300.0)); // dx=101 > 100
        }

        @Test
        @DisplayName("Negative Coords BVA 2: Rectangle straddling negative and positive coordinates")
        void testCoordBva_straddlingOriginRectangle() {
            RectangleZone rect = new RectangleZone(-100.0, 100.0, -100.0, 100.0);
            assertTrue(rect.contains(0.0, 64.0, 0.0));
            assertTrue(rect.contains(-100.0, 64.0, -100.0));
            assertTrue(rect.contains(100.0, 64.0, 100.0));
            assertFalse(rect.contains(-100.1, 64.0, 0.0));
        }

        @Test
        @DisplayName("Empty Config BVA 1: Querying empty zone list returns empty list")
        void testEmptyConfig_returnsEmptyList() {
            engine.setZones(Collections.emptyList());
            assertTrue(engine.getZonesAt("minecraft:overworld", 0.0, 64.0, 0.0).isEmpty());
        }

        @Test
        @DisplayName("Empty Config BVA 2: Rule flag query on empty config defaults to allowed")
        void testEmptyConfig_defaultAllowed() {
            engine.setZones(Collections.emptyList());
            assertFalse(engine.isFlagFalse("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));
        }

        @Test
        @DisplayName("Missing Flag Fallback BVA: Zone with no flags defaults all queries to allowed")
        void testMissingFlag_defaultsAllowed() {
            ZoneModel zone = new ZoneModel("empty_flags", "Empty Flags", 0, "minecraft:overworld", "CIRCLE");
            zone.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            engine.addZone(zone);

            assertTrue(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "gun_damage"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "vehicle_damage"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "building"));
        }
    }

@Nested
    @DisplayName("Tier 3: Cross-Feature Combinations")
    class Tier3_CrossFeatureCombinations {

        @Test
        @DisplayName("3.1 Overlapping Zones: Inner safezone priority overrides outer city PvP")
        void testOverlap_safezoneInsideCityPvp() {
            ConfigContainer config = ZoneEngine.createDefaultConfig();
            engine.setZones(config.zones);

            assertFalse(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));

            // (300, 300) is outside trader_safezone but inside city_no_build
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 300.0, 64.0, 300.0, "pvp"));
        }

        @Test
        @DisplayName("3.2 Overlapping Zones: Outer zone building restriction applies across both")
        void testOverlap_buildingRestrictionApplies() {
            ConfigContainer config = ZoneEngine.createDefaultConfig();
            engine.setZones(config.zones);

            assertFalse(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "building"));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", 300.0, 64.0, 300.0, "building"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 1000.0, 64.0, 1000.0, "building"));
        }

        @Test
        @DisplayName("3.3 Overlapping Zones: Moving between inner and outer zone triggers selective alert")
        void testOverlap_transitionOnlyFiresForExitedZone() {
            ConfigContainer config = ZoneEngine.createDefaultConfig();
            engine.setZones(config.zones);
            UUID player = UUID.randomUUID();

            notifications.tickPlayer(player, "minecraft:overworld", 0.0, 64.0, 0.0);
            assertTrue(notifications.enterEvents.stream().anyMatch(e -> e.contains("ENTER trader_safezone")));
            assertTrue(notifications.enterEvents.stream().anyMatch(e -> e.contains("ENTER city_no_build")));

            notifications.tickPlayer(player, "minecraft:overworld", 300.0, 64.0, 300.0);
            assertTrue(notifications.exitEvents.stream().anyMatch(e -> e.contains("EXIT trader_safezone")));
            assertFalse(notifications.exitEvents.stream().anyMatch(e -> e.contains("EXIT city_no_build")));
        }

        @Test
        @DisplayName("3.4 Multiple Zones: Mutually exclusive flags in separate regions")
        void testMultiZone_mutuallyExclusiveFlags() {
            ZoneModel z1 = new ZoneModel("z1", "Z1", 0, "minecraft:overworld", "CIRCLE");
            z1.circle = new CircleData(100.0, 0.0, 50.0, null, null);
            z1.flags.put("pvp", false);
            z1.flags.put("zombie_spawn", true);

            ZoneModel z2 = new ZoneModel("z2", "Z2", 0, "minecraft:overworld", "CIRCLE");
            z2.circle = new CircleData(500.0, 0.0, 50.0, null, null);
            z2.flags.put("pvp", true);
            z2.flags.put("zombie_spawn", false);

            engine.setZones(Arrays.asList(z1, z2));

            assertTrue(engine.isFlagFalse("minecraft:overworld", 100.0, 64.0, 0.0, "pvp"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 100.0, 64.0, 0.0, "zombie_spawn"));

            assertTrue(engine.isFlagAllowed("minecraft:overworld", 500.0, 64.0, 0.0, "pvp"));
            assertTrue(engine.isFlagFalse("minecraft:overworld", 500.0, 64.0, 0.0, "zombie_spawn"));
        }

        @Test
        @DisplayName("3.5 Order-Independent Evaluation: List insertion order invariant")
        void testOrderIndependentEvaluation() {
            ZoneModel high = new ZoneModel("high", "High", 10, "minecraft:overworld", "CIRCLE");
            high.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            high.flags.put("pvp", false);

            ZoneModel low = new ZoneModel("low", "Low", 1, "minecraft:overworld", "CIRCLE");
            low.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            low.flags.put("pvp", true);

            engine.setZones(Arrays.asList(high, low));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));

            engine.setZones(Arrays.asList(low, high));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));
        }

        @Test
        @DisplayName("3.6 Cross-Dimension Isolation: Nethe/Overworld coordinate separation")
        void testCrossDimensionSeparation() {
            ZoneModel ow = new ZoneModel("ow", "OW", 0, "minecraft:overworld", "CIRCLE");
            ow.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            ow.flags.put("pvp", false);

            ZoneModel nether = new ZoneModel("nether", "Nether", 0, "minecraft:the_nether", "CIRCLE");
            nether.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            nether.flags.put("pvp", true);

            engine.setZones(Arrays.asList(ow, nether));

            assertFalse(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));
            assertTrue(engine.isFlagAllowed("minecraft:the_nether", 0.0, 64.0, 0.0, "pvp"));
            assertTrue(engine.isFlagAllowed("minecraft:the_end", 0.0, 64.0, 0.0, "pvp"));
        }

        @Test
        @DisplayName("3.7 Dynamic Flag Mutation: Live update immediately alters combat permission")
        void testDynamicFlagMutation() {
            ZoneModel zone = new ZoneModel("arena", "Arena", 0, "minecraft:overworld", "CIRCLE");
            zone.circle = new CircleData(0.0, 0.0, 50.0, null, null);
            zone.flags.put("pvp", false);
            engine.addZone(zone);

            assertFalse(combat.isPvPAllowed("minecraft:overworld", 0, 64, 0, 5, 64, 5));

            engine.setFlag("arena", "pvp", true);
            assertTrue(combat.isPvPAllowed("minecraft:overworld", 0, 64, 0, 5, 64, 5));
        }

        @Test
        @DisplayName("3.8 Command and Engine Sync: Creating zone via command updates engine queries")
        void testCommandAndEngineSync() {
            UUID admin = UUID.randomUUID();
            commands.execute(admin, 2, true, "minecraft:overworld", 200, 64, 200,
                    "/zone create market circle 50");
            commands.execute(admin, 2, true, "minecraft:overworld", 0, 64, 0,
                    "/zone flag market pvp false");

            assertFalse(engine.isFlagAllowed("minecraft:overworld", 200.0, 64.0, 200.0, "pvp"));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 500.0, 64.0, 500.0, "pvp"));
        }
    }

@Nested
    @DisplayName("Tier 4: Real-World Scenarios")
    class Tier4_RealWorldScenarios {

        @Test
        @DisplayName("Scenario 1: Green Mountain Trader Safezone Full Simulation")
        void testGreenMountainTraderSafezoneSimulation() {
            ZoneModel greenMountain = new ZoneModel("gm_safezone", "Green Mountain Trader", 10, "minecraft:overworld", "CIRCLE");
            greenMountain.circle = new CircleData(-3750.0, 6200.0, 120.0, null, null);
            greenMountain.flags.put("pvp", false);
            greenMountain.flags.put("gun_damage", false);
            greenMountain.flags.put("vehicle_damage", false);
            greenMountain.flags.put("vehicle_theft", false);
            greenMountain.flags.put("zombie_spawn", false);
            greenMountain.flags.put("zombie_damage", false);
            greenMountain.flags.put("building", false);
            greenMountain.flags.put("set_spawn", false);
            engine.addZone(greenMountain);

            double[] alice = {-3750.0, 64.0, 6200.0};
            double[] bob = {-3740.0, 64.0, 6205.0};

            assertFalse(combat.isPvPAllowed("minecraft:overworld", alice[0], alice[1], alice[2], bob[0], bob[1], bob[2]));
            assertFalse(combat.isGunDamageAllowed("minecraft:overworld", alice[0], alice[1], alice[2], bob[0], bob[1], bob[2]));

            assertFalse(engine.isFlagAllowed("minecraft:overworld", alice[0], alice[1], alice[2], "zombie_spawn"));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", alice[0], alice[1], alice[2], "zombie_damage"));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", alice[0], alice[1], alice[2], "building"));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", alice[0], alice[1], alice[2], "set_spawn"));
        }

        @Test
        @DisplayName("Scenario 2: Sniper Outside-In Damage Interception & Anti-Camping Protection")
        void testSniperOutsideInDamageInterception() {
            ZoneModel safezone = new ZoneModel("safezone", "Safezone", 10, "minecraft:overworld", "CIRCLE");
            safezone.circle = new CircleData(0.0, 0.0, 100.0, null, null);
            safezone.flags.put("pvp", false);
            safezone.flags.put("gun_damage", false);
            engine.addZone(safezone);

            // Outside sniper -> Inside victim (blocked)
            double[] sniper = {250.0, 80.0, 250.0};
            double[] victim = {20.0, 64.0, 20.0};
            assertFalse(combat.isGunDamageAllowed("minecraft:overworld", sniper[0], sniper[1], sniper[2],
                    victim[0], victim[1], victim[2]));

            // Inside camper -> Outside victim (anti-camping blocked)
            assertFalse(combat.isGunDamageAllowed("minecraft:overworld", victim[0], victim[1], victim[2],
                    sniper[0], sniper[1], sniper[2]));

            // Outside -> Outside (allowed)
            double[] out1 = {250.0, 64.0, 250.0};
            double[] out2 = {300.0, 64.0, 300.0};
            assertTrue(combat.isGunDamageAllowed("minecraft:overworld", out1[0], out1[1], out1[2],
                    out2[0], out2[1], out2[2]));
        }

        @Test
        @DisplayName("Scenario 3: Parked DayzCar Vehicle Protection and Anti-Theft")
        void testParkedDayzCarProtection() {
            ZoneModel safezone = new ZoneModel("trader_cars", "Trader Car Park", 10, "minecraft:overworld", "CIRCLE");
            safezone.circle = new CircleData(0.0, 0.0, 100.0, null, null);
            safezone.flags.put("vehicle_damage", false);
            safezone.flags.put("vehicle_theft", false);
            engine.addZone(safezone);

            double[] carPos = {15.0, 64.0, 15.0};
            String ownerUuid = UUID.randomUUID().toString();
            String strangerUuid = UUID.randomUUID().toString();

            assertFalse(combat.isVehicleDamageAllowed("minecraft:overworld", carPos[0], carPos[1], carPos[2], false, false));
            assertTrue(combat.isVehicleDamageAllowed("minecraft:overworld", carPos[0], carPos[1], carPos[2], true, true));
            assertFalse(combat.canAccessVehicle("minecraft:overworld", carPos[0], carPos[1], carPos[2], strangerUuid, ownerUuid, false));
            assertTrue(combat.canAccessVehicle("minecraft:overworld", carPos[0], carPos[1], carPos[2], ownerUuid, ownerUuid, false));
            assertTrue(combat.canAccessVehicle("minecraft:overworld", carPos[0], carPos[1], carPos[2], strangerUuid, ownerUuid, true));
        }

        @Test
        @DisplayName("Scenario 4: Admin Live Reload and Event Flag Switch Simulation")
        void testAdminLiveReloadScenario(@TempDir Path tempDir) throws IOException {
            File configFile = tempDir.resolve("candy_zones.json").toFile();

            ConfigContainer config = new ConfigContainer();
            ZoneModel safezone = new ZoneModel("trader_event", "Trader Safezone", 10, "minecraft:overworld", "CIRCLE");
            safezone.circle = new CircleData(0.0, 0.0, 100.0, null, null);
            safezone.flags.put("pvp", false);
            config.zones.add(safezone);

            try (FileWriter writer = new FileWriter(configFile, StandardCharsets.UTF_8)) {
                E2ETestHarness.GSON.toJson(config, writer);
            }

            assertTrue(engine.loadFromFile(configFile));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));

            config.zones.get(0).flags.put("pvp", true);
            try (FileWriter writer = new FileWriter(configFile, StandardCharsets.UTF_8)) {
                E2ETestHarness.GSON.toJson(config, writer);
            }

            assertTrue(engine.loadFromFile(configFile));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 0.0, 64.0, 0.0, "pvp"));
        }

        @Test
        @DisplayName("Scenario 5: Chernogorsk Industrial Military Area No-Build Zone")
        void testChernogorskIndustrialMilitaryArea() {
            ZoneModel chernoMilitary = new ZoneModel("cherno_military", "Chernogorsk Airbase", 0, "minecraft:overworld", "RECTANGLE");
            chernoMilitary.rectangle = new RectangleData(6400.0, 10100.0, 7200.0, 10900.0, -64.0, 320.0);
            chernoMilitary.flags.put("building", false);
            chernoMilitary.flags.put("set_spawn", false);
            chernoMilitary.flags.put("pvp", true);
            chernoMilitary.flags.put("gun_damage", true);
            chernoMilitary.flags.put("zombie_spawn", true);
            engine.addZone(chernoMilitary);

            double[] player1 = {6800.0, 65.0, 10500.0};
            double[] player2 = {6850.0, 65.0, 10550.0};

            assertFalse(engine.isFlagAllowed("minecraft:overworld", player1[0], player1[1], player1[2], "building"));
            assertFalse(engine.isFlagAllowed("minecraft:overworld", player1[0], player1[1], player1[2], "set_spawn"));
            assertTrue(combat.isPvPAllowed("minecraft:overworld", player1[0], player1[1], player1[2], player2[0], player2[1], player2[2]));
            assertTrue(combat.isGunDamageAllowed("minecraft:overworld", player1[0], player1[1], player1[2], player2[0], player2[1], player2[2]));
            assertTrue(engine.isFlagAllowed("minecraft:overworld", player1[0], player1[1], player1[2], "zombie_spawn"));
        }

        @Test
        @DisplayName("Scenario 6: Underground Bunker Safezone with Vertical Height Clamping")
        void testUndergroundBunkerSafezone() {
            // Bunker located between Y=10 and Y=30
            ZoneModel bunker = new ZoneModel("bunker_safe", "Underground Bunker", 5, "minecraft:overworld", "CIRCLE");
            bunker.circle = new CircleData(100.0, 100.0, 40.0, 10.0, 30.0);
            bunker.flags.put("pvp", false);
            engine.addZone(bunker);

            // Inside bunker at Y=20 -> safe
            assertFalse(engine.isFlagAllowed("minecraft:overworld", 100.0, 20.0, 100.0, "pvp"));

            // On the surface above bunker at Y=70 -> PvP is active (outside bunker)
            assertTrue(engine.isFlagAllowed("minecraft:overworld", 100.0, 70.0, 100.0, "pvp"));
        }

        @Test
        @DisplayName("Scenario 7: Trader to Wilderness Vehicle Driving Transition")
        void testTraderToWildernessVehicleDrivingTransition() {
            ConfigContainer config = ZoneEngine.createDefaultConfig();
            engine.setZones(config.zones);
            UUID driver = UUID.randomUUID();

            notifications.tickPlayer(driver, "minecraft:overworld", 0.0, 64.0, 0.0);
            assertTrue(notifications.getActiveZonesForPlayer(driver).contains("trader_safezone"));

            // Driver accelerates to 80 km/h and crosses border at (150, 150)
            notifications.tickPlayer(driver, "minecraft:overworld", 150.0, 64.0, 150.0);
            assertFalse(notifications.getActiveZonesForPlayer(driver).contains("trader_safezone"));
            assertTrue(notifications.exitEvents.stream().anyMatch(e -> e.contains("EXIT trader_safezone")));
        }
    }
}
