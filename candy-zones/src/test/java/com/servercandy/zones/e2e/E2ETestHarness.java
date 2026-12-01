package com.servercandy.zones.e2e;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

/**
 * Standalone E2E test harness and simulation engine for candy-zones.
 * Exercises geometry containment, JSON schema, rule evaluation, command parsing,
 * and enter/exit notification transitions without launching a full Minecraft server.
 */
public class E2ETestHarness {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
    public static final Pattern ZONE_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]+$");
    public static final Set<String> VALID_FLAGS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "pvp", "gun_damage", "vehicle_damage", "vehicle_theft",
            "zombie_spawn", "zombie_damage", "building", "set_spawn"
    )));

public static class CircleData {
        public double x;
        public double z;
        public double radius;
        public Double min_y;
        public Double max_y;

        public CircleData() {}

        public CircleData(double x, double z, double radius, Double minY, Double maxY) {
            this.x = x;
            this.z = z;
            this.radius = radius;
            this.min_y = minY;
            this.max_y = maxY;
        }
    }

    public static class RectangleData {
        public double min_x;
        public double min_z;
        public double max_x;
        public double max_z;
        public Double min_y;
        public Double max_y;

        public RectangleData() {}

        public RectangleData(double minX, double minZ, double maxX, double maxZ, Double minY, Double maxY) {
            this.min_x = Math.min(minX, maxX);
            this.min_z = Math.min(minZ, maxZ);
            this.max_x = Math.max(minX, maxX);
            this.max_z = Math.max(minZ, maxZ);
            if (minY != null && maxY != null) {
                this.min_y = Math.min(minY, maxY);
                this.max_y = Math.max(minY, maxY);
            } else {
                this.min_y = minY;
                this.max_y = maxY;
            }
        }
    }

    public static class NotificationData {
        public boolean enabled = true;
        public String enter_title = "";
        public String enter_subtitle = "";
        public String enter_actionbar = "";
        public String exit_title = "";
        public String exit_subtitle = "";
        public String exit_actionbar = "";
        public int fade_in = 10;
        public int stay = 40;
        public int fade_out = 10;
    }

    public static class ZoneModel {
        public String id;
        public String name;
        public boolean enabled = true;
        public int priority = 0;
        public String dimension = "minecraft:overworld";
        public String shape; // "CIRCLE" or "RECTANGLE"
        public CircleData circle;
        public RectangleData rectangle;
        public Map<String, Boolean> flags = new HashMap<>();
        public NotificationData notifications = new NotificationData();

        public ZoneModel() {}

        public ZoneModel(String id, String name, int priority, String dimension, String shape) {
            this.id = id;
            this.name = name;
            this.priority = priority;
            this.dimension = dimension;
            this.shape = shape;
        }

        public boolean contains(String dim, double px, double py, double pz) {
            if (dimension != null && !dimension.equalsIgnoreCase(dim)) {
                return false;
            }

            if ("CIRCLE".equalsIgnoreCase(shape)) {
                if (circle == null || circle.radius <= 0) return false;
                if (circle.min_y != null && py < circle.min_y) return false;
                if (circle.max_y != null && py > circle.max_y) return false;
                double dx = px - circle.x;
                double dz = pz - circle.z;
                double radiusSquared = circle.radius * circle.radius;
                return (dx * dx + dz * dz) <= radiusSquared;
            } else if ("RECTANGLE".equalsIgnoreCase(shape)) {
                if (rectangle == null) return false;
                if (rectangle.min_y != null && py < rectangle.min_y) return false;
                if (rectangle.max_y != null && py > rectangle.max_y) return false;
                return px >= rectangle.min_x && px <= rectangle.max_x &&
                       pz >= rectangle.min_z && pz <= rectangle.max_z;
            }
            return false;
        }

        public boolean getFlag(String flag) {
            return flags.getOrDefault(flag, true);
        }
    }

    public static class ConfigContainer {
        public List<ZoneModel> zones = new ArrayList<>();
    }

public static class ZoneEngine {
        private final AtomicReference<List<ZoneModel>> zonesRef = new AtomicReference<>(new CopyOnWriteArrayList<>());

        public ZoneEngine() {}

        public void setZones(List<ZoneModel> zones) {
            List<ZoneModel> copy = new ArrayList<>(zones);
            copy.sort((a, b) -> Integer.compare(b.priority, a.priority)); // Descending priority
            zonesRef.set(copy);
        }

        public List<ZoneModel> getAllZones() {
            return Collections.unmodifiableList(zonesRef.get());
        }

        public Optional<ZoneModel> getZone(String id) {
            return zonesRef.get().stream().filter(z -> z.id.equalsIgnoreCase(id)).findFirst();
        }

        public void addZone(ZoneModel zone) {
            List<ZoneModel> current = new ArrayList<>(zonesRef.get());
            current.removeIf(z -> z.id.equalsIgnoreCase(zone.id));
            current.add(zone);
            setZones(current);
        }

        public boolean removeZone(String id) {
            List<ZoneModel> current = new ArrayList<>(zonesRef.get());
            boolean removed = current.removeIf(z -> z.id.equalsIgnoreCase(id));
            if (removed) {
                setZones(current);
            }
            return removed;
        }

        public boolean setFlag(String zoneId, String flag, boolean value) {
            Optional<ZoneModel> zoneOpt = getZone(zoneId);
            if (zoneOpt.isPresent()) {
                zoneOpt.get().flags.put(flag, value);
                return true;
            }
            return false;
        }

        public List<ZoneModel> getZonesAt(String dimension, double x, double y, double z) {
            List<ZoneModel> result = new ArrayList<>();
            for (ZoneModel zone : zonesRef.get()) {
                if (zone.enabled && zone.contains(dimension, x, y, z)) {
                    result.add(zone);
                }
            }
            return result;
        }

        public boolean isFlagFalse(String dimension, double x, double y, double z, String flag) {
            List<ZoneModel> matching = getZonesAt(dimension, x, y, z);
            if (matching.isEmpty()) return false;
            for (ZoneModel zone : matching) {
                if (zone.flags.containsKey(flag)) {
                    return !zone.flags.get(flag);
                }
            }
            return false; // Default allowed
        }

        public boolean isFlagAllowed(String dimension, double x, double y, double z, String flag) {
            return !isFlagFalse(dimension, x, y, z, flag);
        }

        public void saveToFile(File file) throws IOException {
            ConfigContainer container = new ConfigContainer();
            container.zones = new ArrayList<>(zonesRef.get());
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(container, writer);
            }
        }

        public boolean loadFromFile(File file) {
            if (!file.exists()) {
                ConfigContainer defaults = createDefaultConfig();
                setZones(defaults.zones);
                try {
                    saveToFile(file);
                } catch (IOException e) {
                    // ignore in test fallback
                }
                return true;
            }

            try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
                ConfigContainer container = GSON.fromJson(reader, ConfigContainer.class);
                if (container != null && container.zones != null) {
                    setZones(container.zones);
                    return true;
                }
            } catch (Exception e) {
                // Atomic swap preserves previous state on failure
                return false;
            }
            return false;
        }

        public static ConfigContainer createDefaultConfig() {
            ConfigContainer config = new ConfigContainer();

            ZoneModel trader = new ZoneModel("trader_safezone", "Trader Safezone", 10, "minecraft:overworld", "CIRCLE");
            trader.circle = new CircleData(0.0, 0.0, 100.0, null, null);
            trader.flags.put("pvp", false);
            trader.flags.put("gun_damage", false);
            trader.flags.put("vehicle_damage", false);
            trader.flags.put("vehicle_theft", false);
            trader.flags.put("zombie_spawn", false);
            trader.flags.put("zombie_damage", false);
            trader.flags.put("building", false);
            trader.flags.put("set_spawn", false);
            trader.notifications.enter_title = "§a[✔] Зелёная зона";
            trader.notifications.enter_subtitle = "§7Торговая площадка (PvP выключен)";
            trader.notifications.enter_actionbar = "§aВы вошли в безопасную зону";
            trader.notifications.exit_title = "§c[⚠] Опасная зона";
            trader.notifications.exit_subtitle = "§cВы покинули безопасную зону (PvP включен)";
            trader.notifications.exit_actionbar = "§cВнимание! PvP включен";
            config.zones.add(trader);

            ZoneModel city = new ZoneModel("city_no_build", "City Exclusion Zone", 0, "minecraft:overworld", "RECTANGLE");
            city.rectangle = new RectangleData(-500.0, -500.0, 500.0, 500.0, -64.0, 320.0);
            city.flags.put("pvp", true);
            city.flags.put("gun_damage", true);
            city.flags.put("vehicle_damage", true);
            city.flags.put("vehicle_theft", true);
            city.flags.put("zombie_spawn", true);
            city.flags.put("zombie_damage", true);
            city.flags.put("building", false);
            city.flags.put("set_spawn", false);
            city.notifications.enter_actionbar = "§e[🏗] Городская зона (Строительство запрещено)";
            city.notifications.exit_actionbar = "§7Вы покинули городскую зону";
            config.zones.add(city);

            return config;
        }
    }

public static class CombatSimulation {
        private final ZoneEngine engine;

        public CombatSimulation(ZoneEngine engine) {
            this.engine = engine;
        }

        /**
         * Bi-Directional boundary protection:
         * Blocked if victim is in pvp:false zone OR attacker is in pvp:false zone.
         */
        public boolean isPvPAllowed(String dim, double attackerX, double attackerY, double attackerZ,
                                    double victimX, double victimY, double victimZ) {
            boolean victimBlocked = engine.isFlagFalse(dim, victimX, victimY, victimZ, "pvp");
            boolean attackerBlocked = engine.isFlagFalse(dim, attackerX, attackerY, attackerZ, "pvp");
            return !victimBlocked && !attackerBlocked;
        }

        /**
         * Point Blank gun raycast damage interception:
         * Blocked if victim is in gun_damage:false or pvp:false zone,
         * or shooter is shooting out of gun_damage:false or pvp:false zone.
         */
        public boolean isGunDamageAllowed(String dim, double shooterX, double shooterY, double shooterZ,
                                          double victimX, double victimY, double victimZ) {
            boolean victimProtected = engine.isFlagFalse(dim, victimX, victimY, victimZ, "gun_damage") ||
                                      engine.isFlagFalse(dim, victimX, victimY, victimZ, "pvp");
            boolean shooterRestricted = engine.isFlagFalse(dim, shooterX, shooterY, shooterZ, "gun_damage") ||
                                        engine.isFlagFalse(dim, shooterX, shooterY, shooterZ, "pvp");
            return !victimProtected && !shooterRestricted;
        }

        /**
         * Vehicle damage check (DayzCar):
         * If vehicle in vehicle_damage:false zone, damage is blocked unless it is owner sneak-dismantling.
         */
        public boolean isVehicleDamageAllowed(String dim, double carX, double carY, double carZ,
                                             boolean isAttackerOwner, boolean isAttackerSneaking) {
            if (engine.isFlagFalse(dim, carX, carY, carZ, "vehicle_damage")) {
                return isAttackerOwner && isAttackerSneaking;
            }
            return true;
        }

        /**
         * Vehicle theft check:
         * If in vehicle_theft:false zone, non-owners cannot enter.
         */
        public boolean canAccessVehicle(String dim, double carX, double carY, double carZ,
                                       String playerUuid, String carOwnerUuid, boolean isOp) {
            if (isOp) return true;
            if (engine.isFlagFalse(dim, carX, carY, carZ, "vehicle_theft")) {
                return carOwnerUuid != null && carOwnerUuid.equals(playerUuid);
            }
            return true;
        }
    }

public static class NotificationTrackerSimulator {
        private final ZoneEngine engine;
        private final Map<UUID, Set<String>> playerZoneCache = new ConcurrentHashMap<>();
        private final Map<UUID, double[]> playerPosCache = new ConcurrentHashMap<>();

        public final List<String> enterEvents = new ArrayList<>();
        public final List<String> exitEvents = new ArrayList<>();

        public NotificationTrackerSimulator(ZoneEngine engine) {
            this.engine = engine;
        }

        public void tickPlayer(UUID playerId, String dim, double x, double y, double z) {
            double[] lastPos = playerPosCache.get(playerId);
            if (lastPos != null && lastPos[0] == x && lastPos[1] == y && lastPos[2] == z) {
                return;
            }
            playerPosCache.put(playerId, new double[]{x, y, z});

            Set<String> previousZones = playerZoneCache.getOrDefault(playerId, Collections.emptySet());
            List<ZoneModel> currentZoneList = engine.getZonesAt(dim, x, y, z);
            Set<String> currentZoneIds = new HashSet<>();
            for (ZoneModel zm : currentZoneList) {
                currentZoneIds.add(zm.id);
            }

            for (String zoneId : currentZoneIds) {
                if (!previousZones.contains(zoneId)) {
                    enterEvents.add(playerId + " ENTER " + zoneId);
                }
            }

            for (String zoneId : previousZones) {
                if (!currentZoneIds.contains(zoneId)) {
                    exitEvents.add(playerId + " EXIT " + zoneId);
                }
            }

            playerZoneCache.put(playerId, currentZoneIds);
        }

        public void handleDisconnect(UUID playerId) {
            playerZoneCache.remove(playerId);
            playerPosCache.remove(playerId);
        }

        public Set<String> getActiveZonesForPlayer(UUID playerId) {
            return playerZoneCache.getOrDefault(playerId, Collections.emptySet());
        }
    }

public static class CommandResult {
        public final boolean success;
        public final String message;

        public CommandResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }

    public static class AdminSession {
        public double[] pos1 = null;
        public double[] pos2 = null;
        public String dim1 = null;
        public String dim2 = null;
    }

    public static class CommandDispatcherSimulator {
        private final ZoneEngine engine;
        private final Map<UUID, AdminSession> sessions = new ConcurrentHashMap<>();

        public CommandDispatcherSimulator(ZoneEngine engine) {
            this.engine = engine;
        }

        public CommandResult execute(UUID adminId, int permissionLevel, boolean isPlayer,
                                     String currentDim, double px, double py, double pz,
                                     String commandLine) {
            if (permissionLevel < 2) {
                return new CommandResult(false, "Permission denied. Requires OP level 2.");
            }

            String[] tokens = commandLine.trim().split("\\s+");
            if (tokens.length == 0 || !tokens[0].equalsIgnoreCase("/zone")) {
                return new CommandResult(false, "Invalid command");
            }

            if (tokens.length == 1 || tokens[1].equalsIgnoreCase("list")) {
                return new CommandResult(true, "Zones: " + engine.getAllZones().size());
            }

            String sub = tokens[1].toLowerCase();

            switch (sub) {
                case "pos1":
                    if (!isPlayer) return new CommandResult(false, "This command must be executed by a player.");
                    AdminSession s1 = sessions.computeIfAbsent(adminId, k -> new AdminSession());
                    s1.pos1 = new double[]{px, py, pz};
                    s1.dim1 = currentDim;
                    return new CommandResult(true, "Position 1 set to [" + px + ", " + py + ", " + pz + "]");

                case "pos2":
                    if (!isPlayer) return new CommandResult(false, "This command must be executed by a player.");
                    AdminSession s2 = sessions.computeIfAbsent(adminId, k -> new AdminSession());
                    s2.pos2 = new double[]{px, py, pz};
                    s2.dim2 = currentDim;
                    return new CommandResult(true, "Position 2 set to [" + px + ", " + py + ", " + pz + "]");

                case "create":
                    if (tokens.length < 4) {
                        return new CommandResult(false, "Usage: /zone create <id> circle <radius> OR /zone create <id> rect");
                    }
                    String zoneId = tokens[2];
                    if (!ZONE_ID_PATTERN.matcher(zoneId).matches()) {
                        return new CommandResult(false, "Invalid zone ID. Alphanumeric, dash, and underscore only.");
                    }
                    if (engine.getZone(zoneId).isPresent()) {
                        return new CommandResult(false, "Zone with ID '" + zoneId + "' already exists.");
                    }

                    String shapeType = tokens[3].toLowerCase();
                    if (shapeType.equals("circle")) {
                        if (tokens.length < 5) {
                            return new CommandResult(false, "Usage: /zone create <id> circle <radius>");
                        }
                        if (!isPlayer) return new CommandResult(false, "This command must be executed by a player.");
                        double radius;
                        try {
                            radius = Double.parseDouble(tokens[4]);
                        } catch (NumberFormatException e) {
                            return new CommandResult(false, "Invalid radius number.");
                        }
                        if (radius < 1.0) {
                            return new CommandResult(false, "Radius must be greater than or equal to 1.0.");
                        }

                        ZoneModel zm = new ZoneModel(zoneId, zoneId, 0, currentDim, "CIRCLE");
                        zm.circle = new CircleData(px, pz, radius, null, null);
                        engine.addZone(zm);
                        return new CommandResult(true, "Created circle zone '" + zoneId + "' with radius " + radius);
                    } else if (shapeType.equals("rect")) {
                        AdminSession session = sessions.get(adminId);
                        if (session == null || session.pos1 == null || session.pos2 == null) {
                            return new CommandResult(false, "Please set /zone pos1 and /zone pos2 first.");
                        }
                        if (!session.dim1.equals(session.dim2)) {
                            return new CommandResult(false, "Both positions must be in the same dimension.");
                        }

                        ZoneModel zm = new ZoneModel(zoneId, zoneId, 0, session.dim1, "RECTANGLE");
                        // Normalized with +1.0 block expansion per spec
                        zm.rectangle = new RectangleData(
                                session.pos1[0], session.pos1[2],
                                session.pos2[0] + 1.0, session.pos2[2] + 1.0,
                                Math.min(session.pos1[1], session.pos2[1]),
                                Math.max(session.pos1[1], session.pos2[1]) + 1.0
                        );
                        engine.addZone(zm);
                        return new CommandResult(true, "Created rectangular zone '" + zoneId + "'");
                    }
                    return new CommandResult(false, "Unknown shape: " + shapeType);

                case "flag":
                    if (tokens.length < 5) {
                        return new CommandResult(false, "Usage: /zone flag <id> <flag> <value>");
                    }
                    String targetId = tokens[2];
                    String flagName = tokens[3].toLowerCase();
                    if (!VALID_FLAGS.contains(flagName)) {
                        return new CommandResult(false, "Unknown flag '" + flagName + "'.");
                    }
                    boolean value = Boolean.parseBoolean(tokens[4]);
                    boolean updated = engine.setFlag(targetId, flagName, value);
                    if (!updated) {
                        return new CommandResult(false, "Zone '" + targetId + "' does not exist.");
                    }
                    return new CommandResult(true, "Zone '" + targetId + "' flag '" + flagName + "' set to " + value);

                case "remove":
                    if (tokens.length < 3) {
                        return new CommandResult(false, "Usage: /zone remove <id>");
                    }
                    boolean removed = engine.removeZone(tokens[2]);
                    if (!removed) {
                        return new CommandResult(false, "Zone '" + tokens[2] + "' does not exist.");
                    }
                    return new CommandResult(true, "Zone '" + tokens[2] + "' successfully removed.");

                case "reload":
                    return new CommandResult(true, "CandyZones config reloaded!");

                default:
                    return new CommandResult(false, "Unknown subcommand: " + sub);
            }
        }
    }

public static boolean isProductionClassAvailable(String fqcn) {
        try {
            Class.forName(fqcn);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static Object createProductionCircleZone(double x, double z, double radius, Double minY, Double maxY) {
        try {
            Class<?> clazz = Class.forName("com.servercandy.zones.geometry.CircleZone");
            try {
                // Try (double x, double z, double radius, Double minY, Double maxY)
                return clazz.getConstructor(double.class, double.class, double.class, Double.class, Double.class)
                        .newInstance(x, z, radius, minY, maxY);
            } catch (NoSuchMethodException e) {
                return clazz.getConstructor(double.class, double.class, double.class)
                        .newInstance(x, z, radius);
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static Boolean invokeContains(Object shapeInstance, double x, double y, double z) {
        if (shapeInstance == null) return null;
        try {
            Method m = shapeInstance.getClass().getMethod("contains", double.class, double.class, double.class);
            return (Boolean) m.invoke(shapeInstance, x, y, z);
        } catch (Exception e) {
            return null;
        }
    }
}
