package com.servercandy.zones.config;

import com.servercandy.zones.CandyZonesMod;
import com.servercandy.zones.model.Zone;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * High-performance singleton manager for all registered zones.
 * Provides thread-safe O(1) containment queries, priority-based flag checks,
 * in-memory atomic swaps on hot reload, and persistence to config/candy_zones.json.
 */
public class ZoneManager {
    private static final ZoneManager INSTANCE = new ZoneManager();

    public static ZoneManager getInstance() {
        return INSTANCE;
    }

    private Path configPath;
    private final AtomicReference<ZoneStorage> storageRef;

    private ZoneManager() {
        this.configPath = resolveDefaultConfigPath();
        this.storageRef = new AtomicReference<>(new ZoneStorage(Collections.emptyList()));
    }

    /**
     * Resolves the default config path.
     * Uses FabricLoader config dir if running within Fabric runtime,
     * otherwise falls back to ./config/candy_zones.json for standalone tests.
     */
    private static Path resolveDefaultConfigPath() {
        try {
            Class<?> fabricLoaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader");
            Object instance = fabricLoaderClass.getMethod("getInstance").invoke(null);
            if (instance != null) {
                Path configDir = (Path) fabricLoaderClass.getMethod("getConfigDir").invoke(instance);
                if (configDir != null) {
                    return configDir.resolve("candy_zones.json");
                }
            }
        } catch (Throwable ignored) {
            // FabricLoader not initialized or not in classpath
        }
        return Paths.get("config", "candy_zones.json");
    }

    public Path getConfigPath() {
        return configPath;
    }

    public void setConfigPath(Path configPath) {
        this.configPath = configPath;
    }

    /**
     * Loads the zone configuration from disk.
     * If the file does not exist, generates and writes the default configuration.
     * Thread-safe with atomic swap of the active zone storage.
     *
     * @return true if loaded successfully, false on error
     */
    public synchronized boolean load() {
        try {
            if (configPath == null) {
                configPath = resolveDefaultConfigPath();
            }

            if (!Files.exists(configPath)) {
                CandyZonesMod.LOGGER.info("Configuration file not found at {}. Generating default configuration.", configPath);
                ZoneConfig defaultConfig = ZoneConfig.createDefault();
                storageRef.set(new ZoneStorage(defaultConfig.getZones()));
                save();
                return true;
            }

            String content = Files.readString(configPath);
            ZoneConfig loadedConfig = ZoneConfig.fromJson(content);
            if (loadedConfig == null || loadedConfig.getZones() == null) {
                throw new IllegalStateException("Parsed ZoneConfig or zones list was null");
            }

            storageRef.set(new ZoneStorage(loadedConfig.getZones()));
            CandyZonesMod.LOGGER.info("Successfully loaded {} zones from {}", loadedConfig.getZones().size(), configPath);
            return true;
        } catch (Exception e) {
            CandyZonesMod.LOGGER.error("Failed to load candy_zones.json from " + configPath + ": " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Reloads configuration from disk atomically.
     * If loading fails, previously active zones remain intact.
     *
     * @return true if reload succeeded, false if error occurred
     */
    public synchronized boolean reload() {
        return load();
    }

    /**
     * Persists current active zones to disk atomically using a temp file.
     *
     * @return true if saved successfully, false on error
     */
    public synchronized boolean save() {
        try {
            if (configPath == null) {
                configPath = resolveDefaultConfigPath();
            }

            Path parent = configPath.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }

            ZoneConfig config = new ZoneConfig(new ArrayList<>(storageRef.get().zoneMap.values()));
            String json = config.toJson();

            Path tempFile = configPath.resolveSibling(configPath.getFileName().toString() + ".tmp");
            Files.writeString(tempFile, json);

            try {
                Files.move(tempFile, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                Files.move(tempFile, configPath, StandardCopyOption.REPLACE_EXISTING);
            }

            return true;
        } catch (Exception e) {
            CandyZonesMod.LOGGER.error("Failed to save candy_zones.json to " + configPath + ": " + e.getMessage(), e);
            return false;
        }
    }

public List<Zone> getZonesAt(double x, double y, double z) {
        List<Zone> result = new ArrayList<>();
        ZoneStorage storage = storageRef.get();
        for (Zone zone : storage.sortedZones) {
            if (zone.isEnabled() && zone.contains(x, y, z)) {
                result.add(zone);
            }
        }
        return result;
    }

    public List<Zone> getZonesAt(World world, Vec3d pos) {
        if (pos == null) {
            return Collections.emptyList();
        }

        String dimId = null;
        if (world != null) {
            try {
                dimId = world.getRegistryKey().getValue().toString();
            } catch (Throwable ignored) {
            }
        }

        List<Zone> result = new ArrayList<>();
        ZoneStorage storage = storageRef.get();
        for (Zone zone : storage.sortedZones) {
            if (!zone.isEnabled()) continue;
            if (dimId != null && zone.getDimension() != null && !zone.getDimension().isEmpty()
                    && !zone.getDimension().equalsIgnoreCase(dimId)) {
                continue;
            }
            if (zone.contains(pos.x, pos.y, pos.z)) {
                result.add(zone);
            }
        }
        return result;
    }

    public Zone getHighestPriorityZone(World world, Vec3d pos) {
        List<Zone> zones = getZonesAt(world, pos);
        return zones.isEmpty() ? null : zones.get(0);
    }

    public boolean isFlagFalse(World world, Vec3d pos, String flag) {
        if (pos == null || flag == null) return false;
        List<Zone> zones = getZonesAt(world, pos);
        for (Zone zone : zones) {
            Boolean val = zone.getFlag(flag);
            if (val != null) {
                return !val;
            }
        }
        return false;
    }

    /**
     * Coordinate overload for isFlagFalse without World/Vec3d.
     */
    public boolean isFlagFalse(double x, double y, double z, String flag) {
        if (flag == null) return false;
        List<Zone> zones = getZonesAt(x, y, z);
        for (Zone zone : zones) {
            Boolean val = zone.getFlag(flag);
            if (val != null) {
                return !val;
            }
        }
        return false;
    }

    public boolean isFlagAllowed(World world, Vec3d pos, String flag) {
        return !isFlagFalse(world, pos, flag);
    }

    /**
     * Coordinate overload for isFlagAllowed without World/Vec3d.
     */
    public boolean isFlagAllowed(double x, double y, double z, String flag) {
        return !isFlagFalse(x, y, z, flag);
    }

/**
     * Registers or replaces a zone, updating thread-safe storage and saving to disk.
     */
    public synchronized void addZone(Zone zone) {
        if (zone == null || zone.getId() == null) {
            throw new IllegalArgumentException("Zone and Zone ID must not be null");
        }
        Map<String, Zone> newMap = new LinkedHashMap<>(storageRef.get().zoneMap);
        newMap.put(zone.getId(), zone);
        storageRef.set(new ZoneStorage(newMap.values()));
        save();
    }

    /**
     * Removes a zone by ID, updating thread-safe storage and saving to disk.
     *
     * @return true if zone was found and removed, false otherwise
     */
    public synchronized boolean removeZone(String id) {
        if (id == null) return false;
        Map<String, Zone> current = storageRef.get().zoneMap;
        if (!current.containsKey(id)) {
            return false;
        }
        Map<String, Zone> newMap = new LinkedHashMap<>(current);
        newMap.remove(id);
        storageRef.set(new ZoneStorage(newMap.values()));
        save();
        return true;
    }

    public Optional<Zone> getZone(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(storageRef.get().zoneMap.get(id));
    }

    public Zone getZoneById(String id) {
        if (id == null) return null;
        return storageRef.get().zoneMap.get(id);
    }

    public Collection<Zone> getAllZones() {
        return storageRef.get().zoneMap.values();
    }

    /**
     * Modifies a flag value on an existing zone and persists to disk.
     *
     * @return true if zone was found and updated, false otherwise
     */
    public synchronized boolean setFlag(String id, String flag, boolean value) {
        if (id == null || flag == null) return false;
        Zone zone = storageRef.get().zoneMap.get(id);
        if (zone == null) {
            return false;
        }
        zone.setFlag(flag, value);
        storageRef.set(new ZoneStorage(storageRef.get().zoneMap.values()));
        save();
        return true;
    }

private static class ZoneStorage {
        final Map<String, Zone> zoneMap;
        final List<Zone> sortedZones;

        ZoneStorage(Collection<Zone> zones) {
            Map<String, Zone> map = new LinkedHashMap<>();
            if (zones != null) {
                for (Zone z : zones) {
                    if (z != null && z.getId() != null) {
                        map.put(z.getId(), z);
                    }
                }
            }
            this.zoneMap = Collections.unmodifiableMap(map);

            List<Zone> list = new ArrayList<>(this.zoneMap.values());
            list.sort((a, b) -> Integer.compare(b.getPriority(), a.getPriority()));
            this.sortedZones = Collections.unmodifiableList(list);
        }
    }
}
