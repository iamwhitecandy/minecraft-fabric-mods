package com.servercandy.zones.geometry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Zone Geometry Unit Tests")
class ZoneGeometryTest {

    @Nested
    @DisplayName("CircleZone Tests")
    class CircleZoneTests {

        @Test
        @DisplayName("Test basic containment and boundary edges")
        void testBasicContainmentAndPerimeter() {
            CircleZone zone = new CircleZone(0.0, 0.0, 10.0);

            assertEquals("CIRCLE", zone.getType());
            assertEquals(0.0, zone.getCenterX());
            assertEquals(0.0, zone.getCenterZ());
            assertEquals(10.0, zone.getRadius());
            assertEquals(100.0, zone.getRadiusSquared());
            assertNull(zone.getMinY());
            assertNull(zone.getMaxY());

            assertTrue(zone.contains(0.0, 64.0, 0.0));

            assertTrue(zone.contains(5.0, 64.0, 5.0));   // 25 + 25 = 50 <= 100
            assertTrue(zone.contains(-6.0, 64.0, 7.0));  // 36 + 49 = 85 <= 100

            // Points exactly on the boundary perimeter (distance = 10)
            assertTrue(zone.contains(10.0, 64.0, 0.0));
            assertTrue(zone.contains(-10.0, 64.0, 0.0));
            assertTrue(zone.contains(0.0, 64.0, 10.0));
            assertTrue(zone.contains(0.0, 64.0, -10.0));
            assertTrue(zone.contains(6.0, 64.0, 8.0));   // 36 + 64 = 100 <= 100
            assertTrue(zone.contains(-8.0, 64.0, 6.0));  // 64 + 36 = 100 <= 100

            assertFalse(zone.contains(10.001, 64.0, 0.0));
            assertFalse(zone.contains(0.0, 64.0, 10.001));
            assertFalse(zone.contains(7.1, 64.0, 7.1));  // 50.41 + 50.41 = 100.82 > 100
            assertFalse(zone.contains(20.0, 64.0, 20.0));
        }

        @Test
        @DisplayName("Test circle with negative center and negative coordinates")
        void testNegativeCoordinates() {
            CircleZone zone = new CircleZone(-150.0, -250.0, 50.0);

            assertTrue(zone.contains(-150.0, 0.0, -250.0));

            assertTrue(zone.contains(-100.0, 0.0, -250.0)); // dx = 50, dz = 0
            assertTrue(zone.contains(-200.0, 0.0, -250.0)); // dx = -50, dz = 0
            assertTrue(zone.contains(-150.0, 0.0, -200.0)); // dx = 0, dz = 50
            assertTrue(zone.contains(-150.0, 0.0, -300.0)); // dx = 0, dz = -50

            assertFalse(zone.contains(-99.0, 0.0, -250.0)); // dx = 51
            assertFalse(zone.contains(0.0, 0.0, 0.0));
        }

        @Test
        @DisplayName("Test circle Y vertical boundaries and normalization")
        void testYBoundariesAndNormalization() {
            // Min Y = -64, Max Y = 320
            CircleZone zone = new CircleZone(0.0, 0.0, 20.0, -64.0, 320.0);

            assertTrue(zone.contains(0.0, 0.0, 0.0));
            assertTrue(zone.contains(0.0, -64.0, 0.0));  // exactly at minY
            assertTrue(zone.contains(0.0, 320.0, 0.0));  // exactly at maxY

            assertFalse(zone.contains(0.0, -64.01, 0.0));
            assertFalse(zone.contains(0.0, 320.01, 0.0));
            assertFalse(zone.contains(0.0, -100.0, 0.0));
            assertFalse(zone.contains(0.0, 400.0, 0.0));

            // Inverted inputs normalize: minY=320, maxY=-64
            CircleZone inverted = new CircleZone(0.0, 0.0, 20.0, 320.0, -64.0);
            assertEquals(-64.0, inverted.getMinY());
            assertEquals(320.0, inverted.getMaxY());
            assertTrue(inverted.contains(0.0, 100.0, 0.0));
            assertFalse(inverted.contains(0.0, -100.0, 0.0));
        }

        @Test
        @DisplayName("Test edge cases: zero radius and negative radius")
        void testZeroAndNegativeRadius() {
            CircleZone zeroZone = new CircleZone(10.0, 20.0, 0.0);
            assertTrue(zeroZone.contains(10.0, 50.0, 20.0));
            assertFalse(zeroZone.contains(10.001, 50.0, 20.0));

            assertThrows(IllegalArgumentException.class, () -> new CircleZone(0.0, 0.0, -1.0));
        }
    }

    @Nested
    @DisplayName("RectangleZone Tests")
    class RectangleZoneTests {

        @Test
        @DisplayName("Test basic cuboid containment, edges, and corners")
        void testBasicContainmentAndCorners() {
            RectangleZone rect = new RectangleZone(-100.0, 100.0, -200.0, 200.0, 0.0, 100.0);

            assertEquals("RECTANGLE", rect.getType());
            assertEquals(-100.0, rect.getMinX());
            assertEquals(100.0, rect.getMaxX());
            assertEquals(-200.0, rect.getMinZ());
            assertEquals(200.0, rect.getMaxZ());
            assertEquals(0.0, rect.getMinY());
            assertEquals(100.0, rect.getMaxY());

            assertTrue(rect.contains(0.0, 50.0, 0.0));

            assertTrue(rect.contains(-100.0, 50.0, -200.0));
            assertTrue(rect.contains(-100.0, 50.0, 200.0));
            assertTrue(rect.contains(100.0, 50.0, -200.0));
            assertTrue(rect.contains(100.0, 50.0, 200.0));

            assertTrue(rect.contains(-100.0, 0.0, -200.0));
            assertTrue(rect.contains(100.0, 100.0, 200.0));

            assertFalse(rect.contains(-100.001, 50.0, 0.0));
            assertFalse(rect.contains(100.001, 50.0, 0.0));
            assertFalse(rect.contains(0.0, 50.0, -200.001));
            assertFalse(rect.contains(0.0, 50.0, 200.001));

            assertFalse(rect.contains(0.0, -0.01, 0.0));
            assertFalse(rect.contains(0.0, 100.01, 0.0));
        }

        @Test
        @DisplayName("Test coordinate normalization when coordinates are passed inverted")
        void testCoordinateNormalization() {
            // Passed in reverse order: x1 > x2, z1 > z2, y1 > y2
            RectangleZone rect = new RectangleZone(500.0, -300.0, 800.0, 100.0, 256.0, -64.0);

            assertEquals(-300.0, rect.getMinX());
            assertEquals(500.0, rect.getMaxX());
            assertEquals(100.0, rect.getMinZ());
            assertEquals(800.0, rect.getMaxZ());
            assertEquals(-64.0, rect.getMinY());
            assertEquals(256.0, rect.getMaxY());

            assertTrue(rect.contains(0.0, 64.0, 400.0));
            assertTrue(rect.contains(-300.0, -64.0, 100.0));
            assertTrue(rect.contains(500.0, 256.0, 800.0));

            assertFalse(rect.contains(-300.1, 64.0, 400.0));
            assertFalse(rect.contains(500.1, 64.0, 400.0));
            assertFalse(rect.contains(0.0, 64.0, 99.9));
            assertFalse(rect.contains(0.0, 64.0, 800.1));
        }

        @Test
        @DisplayName("Test infinite height rectangle when Y is null")
        void testInfiniteHeight() {
            RectangleZone rect = new RectangleZone(-50.0, 50.0, -50.0, 50.0);
            assertNull(rect.getMinY());
            assertNull(rect.getMaxY());

            assertTrue(rect.contains(0.0, -1000.0, 0.0));
            assertTrue(rect.contains(0.0, 0.0, 0.0));
            assertTrue(rect.contains(0.0, 10000.0, 0.0));

            assertFalse(rect.contains(50.01, 100.0, 0.0));
        }
    }
}
