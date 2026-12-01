package com.servercandy.zones.config;

import com.google.gson.*;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.geometry.ZoneShape;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Root configuration container for CandyZones with custom GSON polymorphism
 * for ZoneShape (CIRCLE and RECTANGLE) and resilient deserialization.
 */
public class ZoneConfig {
    private List<Zone> zones = new ArrayList<>();

    public ZoneConfig() {
    }

    public ZoneConfig(List<Zone> zones) {
        if (zones != null) {
            this.zones.addAll(zones);
        }
    }

    public List<Zone> getZones() {
        return zones;
    }

    public void setZones(List<Zone> zones) {
        this.zones = zones != null ? new ArrayList<>(zones) : new ArrayList<>();
    }

    /**
     * Constructs the default example configuration:
     * 1. "trader" safezone: circular boundary radius 50 centered at (0, 0)
     * 2. "city_no_build": rectangular boundary from -500 to 500 with building/spawn disabled
     */
    public static ZoneConfig createDefault() {
        List<Zone> defaultZones = new ArrayList<>();

        Zone trader = new Zone("trader", "Trader Safezone", new CircleZone(0.0, 0.0, 50.0))
                .withDimension("minecraft:overworld")
                .withPriority(10)
                .withEnabled(true)
                .withEnterNotifications("§a[✔] Зелёная зона", "§7Торговая площадка (PvP выключен)", "§aВы вошли в безопасную зону")
                .withExitNotifications("§c[⚠] Опасная зона", "§cВы покинули безопасную зону (PvP включен)", "§cВнимание! PvP включен");
        trader.setFlags(ZoneFlags.createDefaultSafezoneFlags());
        defaultZones.add(trader);

        Zone city = new Zone("city_no_build", "City Exclusion Zone",
                new RectangleZone(-500.0, 500.0, -500.0, 500.0, -64.0, 320.0))
                .withDimension("minecraft:overworld")
                .withPriority(0)
                .withEnabled(true)
                .withEnterNotifications("", "", "§e[🏗] Городская зона (Строительство запрещено)")
                .withExitNotifications("", "", "§7Вы покинули городскую зону");
        city.setFlags(ZoneFlags.createDefaultCityFlags());
        defaultZones.add(city);

        return new ZoneConfig(defaultZones);
    }

    public static Gson createGson() {
        return new GsonBuilder()
                .registerTypeHierarchyAdapter(ZoneShape.class, new ZoneShapeAdapter())
                .registerTypeAdapter(Zone.class, new ZoneAdapter())
                .setPrettyPrinting()
                .create();
    }

    private static final Gson GSON = createGson();

    public static Gson getGson() {
        return GSON;
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static ZoneConfig fromJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ZoneConfig();
        }
        return GSON.fromJson(json, ZoneConfig.class);
    }

/**
     * Type adapter for ZoneShape polymorphism supporting CIRCLE and RECTANGLE.
     */
    public static class ZoneShapeAdapter implements JsonSerializer<ZoneShape>, JsonDeserializer<ZoneShape> {
        @Override
        public JsonElement serialize(ZoneShape src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject obj = new JsonObject();
            if (src instanceof CircleZone circle) {
                obj.addProperty("type", "CIRCLE");
                obj.addProperty("centerX", circle.getCenterX());
                obj.addProperty("centerZ", circle.getCenterZ());
                obj.addProperty("radius", circle.getRadius());
                if (circle.getMinY() != null) obj.addProperty("minY", circle.getMinY());
                if (circle.getMaxY() != null) obj.addProperty("maxY", circle.getMaxY());
            } else if (src instanceof RectangleZone rect) {
                obj.addProperty("type", "RECTANGLE");
                obj.addProperty("minX", rect.getMinX());
                obj.addProperty("maxX", rect.getMaxX());
                obj.addProperty("minZ", rect.getMinZ());
                obj.addProperty("maxZ", rect.getMaxZ());
                if (rect.getMinY() != null) obj.addProperty("minY", rect.getMinY());
                if (rect.getMaxY() != null) obj.addProperty("maxY", rect.getMaxY());
            } else if (src != null) {
                obj.addProperty("type", src.getType());
            }
            return obj;
        }

        @Override
        public ZoneShape deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            if (!json.isJsonObject()) {
                throw new JsonParseException("ZoneShape must be a JSON object, got: " + json);
            }
            JsonObject obj = json.getAsJsonObject();
            String type = getStringFlexible(obj, "type", "shape");

            if (type == null) {
                if (obj.has("radius") || obj.has("centerX") || obj.has("center_x") || obj.has("x")) {
                    type = "CIRCLE";
                } else if (obj.has("minX") || obj.has("min_x") || obj.has("maxX") || obj.has("max_x")) {
                    type = "RECTANGLE";
                } else {
                    throw new JsonParseException("Unable to determine ZoneShape type from JSON: " + json);
                }
            }

            if ("CIRCLE".equalsIgnoreCase(type)) {
                double centerX = getDoubleFlexible(obj, 0.0, "centerX", "center_x", "x");
                double centerZ = getDoubleFlexible(obj, 0.0, "centerZ", "center_z", "z");
                double radius = getDoubleFlexible(obj, 0.0, "radius", "r");
                Double minY = getNullableDoubleFlexible(obj, "minY", "min_y");
                Double maxY = getNullableDoubleFlexible(obj, "maxY", "max_y");
                return new CircleZone(centerX, centerZ, radius, minY, maxY);
            } else if ("RECTANGLE".equalsIgnoreCase(type)) {
                double minX = getDoubleFlexible(obj, 0.0, "minX", "min_x", "x1");
                double maxX = getDoubleFlexible(obj, 0.0, "maxX", "max_x", "x2");
                double minZ = getDoubleFlexible(obj, 0.0, "minZ", "min_z", "z1");
                double maxZ = getDoubleFlexible(obj, 0.0, "maxZ", "max_z", "z2");
                Double minY = getNullableDoubleFlexible(obj, "minY", "min_y", "y1");
                Double maxY = getNullableDoubleFlexible(obj, "maxY", "max_y", "y2");
                return new RectangleZone(minX, maxX, minZ, maxZ, minY, maxY);
            } else {
                throw new JsonParseException("Unsupported ZoneShape type: " + type);
            }
        }
    }

    /**
     * Type adapter for Zone supporting both flat and nested schemas.
     */
    public static class ZoneAdapter implements JsonSerializer<Zone>, JsonDeserializer<Zone> {
        @Override
        public JsonElement serialize(Zone zone, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject obj = new JsonObject();
            obj.addProperty("id", zone.getId());
            obj.addProperty("name", zone.getName());
            obj.addProperty("dimension", zone.getDimension());
            obj.addProperty("priority", zone.getPriority());
            obj.addProperty("enabled", zone.isEnabled());
            if (zone.getShape() != null) {
                obj.add("shape", context.serialize(zone.getShape(), ZoneShape.class));
            }
            if (zone.getFlags() != null) {
                obj.add("flags", context.serialize(zone.getFlags()));
            }

            if (!zone.getEnterTitle().isEmpty()) obj.addProperty("enterTitle", zone.getEnterTitle());
            if (!zone.getEnterSubtitle().isEmpty()) obj.addProperty("enterSubtitle", zone.getEnterSubtitle());
            if (!zone.getEnterActionBar().isEmpty()) obj.addProperty("enterActionBar", zone.getEnterActionBar());
            if (!zone.getExitTitle().isEmpty()) obj.addProperty("exitTitle", zone.getExitTitle());
            if (!zone.getExitSubtitle().isEmpty()) obj.addProperty("exitSubtitle", zone.getExitSubtitle());
            if (!zone.getExitActionBar().isEmpty()) obj.addProperty("exitActionBar", zone.getExitActionBar());

            return obj;
        }

        @Override
        public Zone deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            if (!json.isJsonObject()) {
                throw new JsonParseException("Zone must be a JSON object, got: " + json);
            }
            JsonObject obj = json.getAsJsonObject();

            Zone zone = new Zone();
            zone.setId(getStringFlexible(obj, "id"));
            zone.setName(getStringFlexible(obj, "name"));

            String dim = getStringFlexible(obj, "dimension");
            if (dim != null) {
                zone.setDimension(dim);
            }

            if (obj.has("priority")) {
                zone.setPriority(obj.get("priority").getAsInt());
            }
            if (obj.has("enabled")) {
                zone.setEnabled(obj.get("enabled").getAsBoolean());
            }

            ZoneShape shape = null;
            if (obj.has("shape")) {
                JsonElement shapeElem = obj.get("shape");
                if (shapeElem.isJsonObject()) {
                    shape = context.deserialize(shapeElem, ZoneShape.class);
                } else if (shapeElem.isJsonPrimitive()) {
                    String shapeType = shapeElem.getAsString();
                    if ("CIRCLE".equalsIgnoreCase(shapeType)) {
                        JsonObject cObj = obj.has("circle") && obj.get("circle").isJsonObject()
                                ? obj.getAsJsonObject("circle") : obj;
                        shape = context.deserialize(cObj, ZoneShape.class);
                    } else if ("RECTANGLE".equalsIgnoreCase(shapeType)) {
                        JsonObject rObj = obj.has("rectangle") && obj.get("rectangle").isJsonObject()
                                ? obj.getAsJsonObject("rectangle") : obj;
                        shape = context.deserialize(rObj, ZoneShape.class);
                    }
                }
            } else if (obj.has("circle") && obj.get("circle").isJsonObject()) {
                shape = context.deserialize(obj.getAsJsonObject("circle"), ZoneShape.class);
            } else if (obj.has("rectangle") && obj.get("rectangle").isJsonObject()) {
                shape = context.deserialize(obj.getAsJsonObject("rectangle"), ZoneShape.class);
            }
            zone.setShape(shape);

            if (obj.has("flags") && obj.get("flags").isJsonObject()) {
                Map<String, Boolean> flagMap = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> entry : obj.getAsJsonObject("flags").entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        flagMap.put(entry.getKey().toLowerCase(), entry.getValue().getAsBoolean());
                    }
                }
                zone.setFlags(flagMap);
            }

            JsonObject notifObj = (obj.has("notifications") && obj.get("notifications").isJsonObject())
                    ? obj.getAsJsonObject("notifications")
                    : obj;

            String enterTitle = getStringFlexible(notifObj, "enterTitle", "enter_title");
            if (enterTitle == null && notifObj != obj) enterTitle = getStringFlexible(obj, "enterTitle", "enter_title");
            zone.setEnterTitle(enterTitle != null ? enterTitle : "");

            String enterSub = getStringFlexible(notifObj, "enterSubtitle", "enter_subtitle");
            if (enterSub == null && notifObj != obj) enterSub = getStringFlexible(obj, "enterSubtitle", "enter_subtitle");
            zone.setEnterSubtitle(enterSub != null ? enterSub : "");

            String enterAction = getStringFlexible(notifObj, "enterActionBar", "enter_actionbar", "enter_action_bar");
            if (enterAction == null && notifObj != obj) enterAction = getStringFlexible(obj, "enterActionBar", "enter_actionbar", "enter_action_bar");
            zone.setEnterActionBar(enterAction != null ? enterAction : "");

            String exitTitle = getStringFlexible(notifObj, "exitTitle", "exit_title");
            if (exitTitle == null && notifObj != obj) exitTitle = getStringFlexible(obj, "exitTitle", "exit_title");
            zone.setExitTitle(exitTitle != null ? exitTitle : "");

            String exitSub = getStringFlexible(notifObj, "exitSubtitle", "exit_subtitle");
            if (exitSub == null && notifObj != obj) exitSub = getStringFlexible(obj, "exitSubtitle", "exit_subtitle");
            zone.setExitSubtitle(exitSub != null ? exitSub : "");

            String exitAction = getStringFlexible(notifObj, "exitActionBar", "exit_actionbar", "exit_action_bar");
            if (exitAction == null && notifObj != obj) exitAction = getStringFlexible(obj, "exitActionBar", "exit_actionbar", "exit_action_bar");
            zone.setExitActionBar(exitAction != null ? exitAction : "");

            return zone;
        }
    }

    private static String getStringFlexible(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                return obj.get(key).getAsString();
            }
        }
        return null;
    }

    private static double getDoubleFlexible(JsonObject obj, double defaultVal, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                return obj.get(key).getAsDouble();
            }
        }
        return defaultVal;
    }

    private static Double getNullableDoubleFlexible(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                return obj.get(key).getAsDouble();
            }
        }
        return null;
    }
}
