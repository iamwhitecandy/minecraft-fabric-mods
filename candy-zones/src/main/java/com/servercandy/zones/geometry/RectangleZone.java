package com.servercandy.zones.geometry;

import java.util.Objects;

/**
 * Axis-Aligned Bounding Box (AABB) zone boundary defined by horizontal bounds [minX, maxX]
 * and [minZ, maxZ], with optional vertical clipping [minY, maxY].
 * Coordinates are automatically normalized so min <= max.
 */
public class RectangleZone implements ZoneShape {
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;
    private final Double minY;
    private final Double maxY;

    public RectangleZone(double x1, double x2, double z1, double z2) {
        this(x1, x2, z1, z2, null, null);
    }

    public RectangleZone(double x1, double x2, double z1, double z2, Double y1, Double y2) {
        this.minX = Math.min(x1, x2);
        this.maxX = Math.max(x1, x2);
        this.minZ = Math.min(z1, z2);
        this.maxZ = Math.max(z1, z2);

        if (y1 != null && y2 != null) {
            this.minY = Math.min(y1, y2);
            this.maxY = Math.max(y1, y2);
        } else {
            this.minY = y1;
            this.maxY = y2;
        }
    }

    @Override
    public boolean contains(double x, double y, double z) {
        if (minY != null && y < minY) {
            return false;
        }
        if (maxY != null && y > maxY) {
            return false;
        }
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    @Override
    public String getType() {
        return "RECTANGLE";
    }

    public double getMinX() {
        return minX;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMinZ() {
        return minZ;
    }

    public double getMaxZ() {
        return maxZ;
    }

    public Double getMinY() {
        return minY;
    }

    public Double getMaxY() {
        return maxY;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RectangleZone that = (RectangleZone) o;
        return Double.compare(that.minX, minX) == 0 &&
                Double.compare(that.maxX, maxX) == 0 &&
                Double.compare(that.minZ, minZ) == 0 &&
                Double.compare(that.maxZ, maxZ) == 0 &&
                Objects.equals(minY, that.minY) &&
                Objects.equals(maxY, that.maxY);
    }

    @Override
    public int hashCode() {
        return Objects.hash(minX, maxX, minZ, maxZ, minY, maxY);
    }

    @Override
    public String toString() {
        return "RectangleZone{" +
                "xRange=[" + minX + ", " + maxX + "]" +
                ", zRange=[" + minZ + ", " + maxZ + "]" +
                ", yRange=[" + minY + ", " + maxY + "]" +
                '}';
    }
}
