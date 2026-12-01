package com.servercandy.zones.geometry;

import java.util.Objects;

/**
 * Cylindrical zone boundary centered at (centerX, centerZ) with a given radius.
 * Supports optional vertical clipping between minY and maxY.
 * Precalculates radiusSquared for O(1) nanosecond containment checking without square roots.
 */
public class CircleZone implements ZoneShape {
    private final double centerX;
    private final double centerZ;
    private final double radius;
    private final double radiusSquared;
    private final Double minY;
    private final Double maxY;

    public CircleZone(double centerX, double centerZ, double radius) {
        this(centerX, centerZ, radius, null, null);
    }

    public CircleZone(double centerX, double centerZ, double radius, Double minY, Double maxY) {
        if (radius < 0) {
            throw new IllegalArgumentException("Radius cannot be negative: " + radius);
        }
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.radius = radius;
        this.radiusSquared = radius * radius;

        if (minY != null && maxY != null && minY > maxY) {
            this.minY = maxY;
            this.maxY = minY;
        } else {
            this.minY = minY;
            this.maxY = maxY;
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
        double dx = x - centerX;
        double dz = z - centerZ;
        return (dx * dx + dz * dz) <= radiusSquared;
    }

    @Override
    public String getType() {
        return "CIRCLE";
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterZ() {
        return centerZ;
    }

    public double getRadius() {
        return radius;
    }

    public double getRadiusSquared() {
        return radiusSquared;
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
        CircleZone that = (CircleZone) o;
        return Double.compare(that.centerX, centerX) == 0 &&
                Double.compare(that.centerZ, centerZ) == 0 &&
                Double.compare(that.radius, radius) == 0 &&
                Objects.equals(minY, that.minY) &&
                Objects.equals(maxY, that.maxY);
    }

    @Override
    public int hashCode() {
        return Objects.hash(centerX, centerZ, radius, minY, maxY);
    }

    @Override
    public String toString() {
        return "CircleZone{" +
                "center=[" + centerX + ", " + centerZ + "]" +
                ", radius=" + radius +
                ", yRange=[" + minY + ", " + maxY + "]" +
                '}';
    }
}
