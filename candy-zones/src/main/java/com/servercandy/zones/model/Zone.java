package com.servercandy.zones.model;

import com.servercandy.zones.geometry.ZoneShape;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Zone {
    private String id;
    private String name;
    private String dimension = "minecraft:overworld";
    private int priority = 0;
    private boolean enabled = true;
    private ZoneShape shape;
    private Map<String, Boolean> flags = new LinkedHashMap<>();

    private String enterTitle = "";
    private String enterSubtitle = "";
    private String enterActionBar = "";

    private String exitTitle = "";
    private String exitSubtitle = "";
    private String exitActionBar = "";

    public Zone() {
    }

    public Zone(String id, String name, ZoneShape shape) {
        this.id = id;
        this.name = name;
        this.shape = shape;
    }

    public Zone(String id, String name, ZoneShape shape, Map<String, Boolean> flags) {
        this.id = id;
        this.name = name;
        this.shape = shape;
        if (flags != null) {
            this.flags.putAll(flags);
        }
    }

    public boolean contains(double x, double y, double z) {
        return enabled && shape != null && shape.contains(x, y, z);
    }

    public Boolean getFlag(String flag) {
        if (flag == null) return null;
        return flags.get(flag.toLowerCase());
    }

    public boolean isFlagAllowed(String flag) {
        Boolean value = getFlag(flag);
        if (value != null) {
            return value;
        }
        return ZoneFlags.getDefault(flag);
    }

    public void setFlag(String flag, boolean value) {
        if (flag != null) {
            flags.put(flag.toLowerCase(), value);
        }
    }

public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDimension() {
        return dimension;
    }

    public void setDimension(String dimension) {
        this.dimension = dimension;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public ZoneShape getShape() {
        return shape;
    }

    public void setShape(ZoneShape shape) {
        this.shape = shape;
    }

    public Map<String, Boolean> getFlags() {
        return flags;
    }

    public void setFlags(Map<String, Boolean> flags) {
        this.flags = flags != null ? new LinkedHashMap<>(flags) : new LinkedHashMap<>();
    }

    public String getEnterTitle() {
        return enterTitle != null ? enterTitle : "";
    }

    public void setEnterTitle(String enterTitle) {
        this.enterTitle = enterTitle;
    }

    public String getEnterSubtitle() {
        return enterSubtitle != null ? enterSubtitle : "";
    }

    public void setEnterSubtitle(String enterSubtitle) {
        this.enterSubtitle = enterSubtitle;
    }

    public String getEnterActionBar() {
        return enterActionBar != null ? enterActionBar : "";
    }

    public void setEnterActionBar(String enterActionBar) {
        this.enterActionBar = enterActionBar;
    }

    public String getExitTitle() {
        return exitTitle != null ? exitTitle : "";
    }

    public void setExitTitle(String exitTitle) {
        this.exitTitle = exitTitle;
    }

    public String getExitSubtitle() {
        return exitSubtitle != null ? exitSubtitle : "";
    }

    public void setExitSubtitle(String exitSubtitle) {
        this.exitSubtitle = exitSubtitle;
    }

    public String getExitActionBar() {
        return exitActionBar != null ? exitActionBar : "";
    }

    public void setExitActionBar(String exitActionBar) {
        this.exitActionBar = exitActionBar;
    }

public Zone withDimension(String dimension) {
        this.dimension = dimension;
        return this;
    }

    public Zone withPriority(int priority) {
        this.priority = priority;
        return this;
    }

    public Zone withEnabled(boolean enabled) {
        this.enabled = enabled;
        return this;
    }

    public Zone withEnterNotifications(String title, String subtitle, String actionBar) {
        this.enterTitle = title;
        this.enterSubtitle = subtitle;
        this.enterActionBar = actionBar;
        return this;
    }

    public Zone withExitNotifications(String title, String subtitle, String actionBar) {
        this.exitTitle = title;
        this.exitSubtitle = subtitle;
        this.exitActionBar = actionBar;
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Zone zone = (Zone) o;
        return Objects.equals(id, zone.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Zone{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", dimension='" + dimension + '\'' +
                ", priority=" + priority +
                ", enabled=" + enabled +
                ", shape=" + shape +
                ", flags=" + flags +
                '}';
    }
}
