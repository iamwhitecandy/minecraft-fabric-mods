package com.servercandy.zones.geometry;

public interface ZoneShape {

    /**
     * Checks if coordinates (x, y, z) are contained within this shape boundary.
     *
     * @param x X coordinate
     * @param y Y coordinate
     * @param z Z coordinate
     * @return true if point is inside or on the boundary
     */
    boolean contains(double x, double y, double z);

    String getType();
}
