package com.servercandy.zones.geometry;

import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Geometry Boundary & Precision Tests")
public class GeometryAdversarialChallengeTest {

    private static final double EPSILON_MICRO = 1e-6;

    @Nested
    @DisplayName("Challenge 1: Mathematical Accuracy of Circle Containment")
    class CircleMathematicalAccuracyChallenge {

        @Test
        @DisplayName("Test exact Pythagorean triples on circle perimeter (dx^2 + dz^2 == r^2)")
        void testExactRadiusPerimeterPythagoreanTriples() {
            // Primitive Pythagorean triples (a, b, c) where a^2 + b^2 = c^2 exactly in double arithmetic
            int[][] triples = {
                {3, 4, 5},
                {5, 12, 13},
                {8, 15, 17},
                {7, 24, 25},
                {20, 21, 29},
                {12, 35, 37},
                {9, 40, 41},
                {28, 45, 53},
                {33, 56, 65},
                {16, 63, 65}
            };

            for (int[] triple : triples) {
                double a = triple[0];
                double b = triple[1];
                double r = triple[2];

                CircleZone originZone = new CircleZone(0.0, 0.0, r);
                assertEquals(r * r, originZone.getRadiusSquared(), "Radius squared must match exact multiplication");

                // All 8 symmetric reflections on the circle perimeter must be strictly TRUE (contained)
                assertTrue(originZone.contains(a, 0.0, b), "Point (a, b) must be contained for r=" + r);
                assertTrue(originZone.contains(-a, 0.0, b), "Point (-a, b) must be contained for r=" + r);
                assertTrue(originZone.contains(a, 0.0, -b), "Point (a, -b) must be contained for r=" + r);
                assertTrue(originZone.contains(-a, 0.0, -b), "Point (-a, -b) must be contained for r=" + r);
                assertTrue(originZone.contains(b, 0.0, a), "Point (b, a) must be contained for r=" + r);
                assertTrue(originZone.contains(-b, 0.0, a), "Point (-b, a) must be contained for r=" + r);
                assertTrue(originZone.contains(b, 0.0, -a), "Point (b, -a) must be contained for r=" + r);
                assertTrue(originZone.contains(-b, 0.0, -a), "Point (-b, -a) must be contained for r=" + r);

                // Cardinal boundary points (exact coordinates)
                assertTrue(originZone.contains(r, 0.0, 0.0), "(r, 0) must be contained");
                assertTrue(originZone.contains(-r, 0.0, 0.0), "(-r, 0) must be contained");
                assertTrue(originZone.contains(0.0, 0.0, r), "(0, r) must be contained");
                assertTrue(originZone.contains(0.0, 0.0, -r), "(0, -r) must be contained");

                double cx = 1000.0;
                double cz = -2000.0;
                CircleZone intOffsetZone = new CircleZone(cx, cz, r);
                assertTrue(intOffsetZone.contains(cx + a, 0.0, cz + b), "Offset (cx + a, cz + b) must be contained");
                assertTrue(intOffsetZone.contains(cx - b, 0.0, cz + a), "Offset (cx - b, cz + a) must be contained");
            }
        }

        @Test
        @DisplayName("Test boundary precision: r - 10^-6 (inside) vs r + 10^-6 (outside)")
        void testBoundaryEpsilonInsideAndOutside() {
            double[] radii = {0.1, 1.0, 5.0, 10.0, 50.0, 100.0, 1000.0, 100000.0};

            for (double r : radii) {
                CircleZone zone = new CircleZone(100.0, -200.0, r);

                // Inside: r - 10^-6 -> MUST be true
                assertTrue(zone.contains(100.0 + (r - EPSILON_MICRO), 64.0, -200.0),
                        "Point at (r - 10^-6) along East must be inside for r=" + r);
                assertTrue(zone.contains(100.0 - (r - EPSILON_MICRO), 64.0, -200.0),
                        "Point at (r - 10^-6) along West must be inside for r=" + r);
                assertTrue(zone.contains(100.0, 64.0, -200.0 + (r - EPSILON_MICRO)),
                        "Point at (r - 10^-6) along South must be inside for r=" + r);
                assertTrue(zone.contains(100.0, 64.0, -200.0 - (r - EPSILON_MICRO)),
                        "Point at (r - 10^-6) along North must be inside for r=" + r);

                // Exact cardinal boundary: r -> MUST be true
                assertTrue(zone.contains(100.0 + r, 64.0, -200.0), "Boundary along East must be inside for r=" + r);
                assertTrue(zone.contains(100.0 - r, 64.0, -200.0), "Boundary along West must be inside for r=" + r);
                assertTrue(zone.contains(100.0, 64.0, -200.0 + r), "Boundary along South must be inside for r=" + r);
                assertTrue(zone.contains(100.0, 64.0, -200.0 - r), "Boundary along North must be inside for r=" + r);

                // Outside: r + 10^-6 -> MUST be false
                assertFalse(zone.contains(100.0 + (r + EPSILON_MICRO), 64.0, -200.0),
                        "Point at (r + 10^-6) along East must be outside for r=" + r);
                assertFalse(zone.contains(100.0 - (r + EPSILON_MICRO), 64.0, -200.0),
                        "Point at (r + 10^-6) along West must be outside for r=" + r);
                assertFalse(zone.contains(100.0, 64.0, -200.0 + (r + EPSILON_MICRO)),
                        "Point at (r + 10^-6) along South must be outside for r=" + r);
                assertFalse(zone.contains(100.0, 64.0, -200.0 - (r + EPSILON_MICRO)),
                        "Point at (r + 10^-6) along North must be outside for r=" + r);

                // Inside: r - 10^-6 -> MUST be true
                // Outside: r + 10^-6 -> MUST be false
                double unitX = 0.6;
                double unitZ = 0.8;
                double rInside = r - EPSILON_MICRO;
                double rOutside = r + EPSILON_MICRO;

                assertTrue(zone.contains(100.0 + unitX * rInside, 64.0, -200.0 + unitZ * rInside),
                        "Diagonal point at (r - 10^-6) must be inside for r=" + r);
                assertFalse(zone.contains(100.0 + unitX * rOutside, 64.0, -200.0 + unitZ * rOutside),
                        "Diagonal point at (r + 10^-6) must be outside for r=" + r);

                // Exact boundary on origin-centered circle (where no float cancellation occurs)
                CircleZone originZone = new CircleZone(0.0, 0.0, r);
                assertTrue(originZone.contains(unitX * r, 64.0, unitZ * r),
                        "Exact diagonal boundary point at origin must be inside for r=" + r);
            }
        }

        @Test
        @DisplayName("Test micro-radius and extreme world coordinates")
        void testMicroRadiusAndExtremeCoordinates() {
            // Micro-radius 0.001 (1 millimeter)
            CircleZone microZone = new CircleZone(0.0, 0.0, 0.001);
            assertTrue(microZone.contains(0.0, 0.0, 0.0));
            assertTrue(microZone.contains(0.001, 0.0, 0.0));
            assertTrue(microZone.contains(0.000999, 0.0, 0.0));
            assertFalse(microZone.contains(0.001001, 0.0, 0.0));

            // Giant world border scale: center at (29,999,900, -29,999,900), radius 100
            double cx = 29_999_900.0;
            double cz = -29_999_900.0;
            CircleZone borderZone = new CircleZone(cx, cz, 100.0);
            assertTrue(borderZone.contains(cx, 64.0, cz));
            assertTrue(borderZone.contains(cx + 100.0, 64.0, cz));
            assertTrue(borderZone.contains(cx + 99.999999, 64.0, cz));
            assertFalse(borderZone.contains(cx + 100.000001, 64.0, cz));
            assertFalse(borderZone.contains(cx + 101.0, 64.0, cz));

            // Giant radius: 1,000,000 blocks (1 million)
            CircleZone giantZone = new CircleZone(0.0, 0.0, 1_000_000.0);
            assertTrue(giantZone.contains(999_999.0, 0.0, 0.0));
            assertTrue(giantZone.contains(1_000_000.0, 0.0, 0.0));
            assertFalse(giantZone.contains(1_000_000.1, 0.0, 0.0));
            assertFalse(giantZone.contains(1_000_001.0, 0.0, 0.0));
        }

        @Test
        @DisplayName("Test non-finite coordinate inputs (NaN, Infs) for X and Z")
        void testNonFiniteInputs() {
            CircleZone boundedZone = new CircleZone(0.0, 0.0, 50.0, -64.0, 320.0);
            assertFalse(boundedZone.contains(Double.NaN, 64.0, 0.0), "NaN X must return false");
            assertFalse(boundedZone.contains(0.0, 64.0, Double.NaN), "NaN Z must return false");
            assertFalse(boundedZone.contains(Double.POSITIVE_INFINITY, 64.0, 0.0), "Inf X must return false");
            assertFalse(boundedZone.contains(Double.NEGATIVE_INFINITY, 64.0, 0.0), "-Inf X must return false");
            assertFalse(boundedZone.contains(0.0, 64.0, Double.POSITIVE_INFINITY), "Inf Z must return false");
            assertFalse(boundedZone.contains(0.0, Double.POSITIVE_INFINITY, 0.0), "Inf Y on bounded cylinder must return false");
            assertFalse(boundedZone.contains(0.0, Double.NEGATIVE_INFINITY, 0.0), "-Inf Y on bounded cylinder must return false");

            CircleZone infiniteHeightZone = new CircleZone(0.0, 0.0, 50.0);
            assertFalse(infiniteHeightZone.contains(Double.NaN, 0.0, 0.0), "NaN X must return false even if Y is unclipped");
            assertFalse(infiniteHeightZone.contains(0.0, 0.0, Double.NaN), "NaN Z must return false even if Y is unclipped");
            assertFalse(infiniteHeightZone.contains(Double.POSITIVE_INFINITY, 0.0, 0.0), "Inf X must return false");
            assertFalse(infiniteHeightZone.contains(0.0, 0.0, Double.POSITIVE_INFINITY), "Inf Z must return false");
        }
    }

    @Nested
    @DisplayName("Challenge 2: Rectangle Boundary Normalization & Clamping")
    class RectangleBoundaryNormalizationChallenge {

        @Test
        @DisplayName("Test all 8 axis inversion permutations for coordinates (x1<>x2, z1<>z2, y1<>y2)")
        void testAllInversionPermutations() {
            double xA = -150.0, xB = 250.0;
            double zA = -300.0, zB = 100.0;
            double yA = -64.0, yB = 320.0;

            for (int mask = 0; mask < 8; mask++) {
                double x1 = (mask & 1) != 0 ? xB : xA;
                double x2 = (mask & 1) != 0 ? xA : xB;
                double z1 = (mask & 2) != 0 ? zB : zA;
                double z2 = (mask & 2) != 0 ? zA : zB;
                double y1 = (mask & 4) != 0 ? yB : yA;
                double y2 = (mask & 4) != 0 ? yA : yB;

                RectangleZone rect = new RectangleZone(x1, x2, z1, z2, y1, y2);

                assertEquals(xA, rect.getMinX(), "Normalized minX mismatch for mask=" + mask);
                assertEquals(xB, rect.getMaxX(), "Normalized maxX mismatch for mask=" + mask);
                assertEquals(zA, rect.getMinZ(), "Normalized minZ mismatch for mask=" + mask);
                assertEquals(zB, rect.getMaxZ(), "Normalized maxZ mismatch for mask=" + mask);
                assertEquals(yA, rect.getMinY(), "Normalized minY mismatch for mask=" + mask);
                assertEquals(yB, rect.getMaxY(), "Normalized maxY mismatch for mask=" + mask);

                for (double cx : new double[]{xA, xB}) {
                    for (double cz : new double[]{zA, zB}) {
                        for (double cy : new double[]{yA, yB}) {
                            assertTrue(rect.contains(cx, cy, cz),
                                    String.format("Corner (%f, %f, %f) must be contained for mask=%d", cx, cy, cz, mask));
                        }
                    }
                }

                assertTrue(rect.contains(50.0, 128.0, -100.0));

                assertFalse(rect.contains(xA - EPSILON_MICRO, 128.0, -100.0));
                assertFalse(rect.contains(xB + EPSILON_MICRO, 128.0, -100.0));
                assertFalse(rect.contains(50.0, 128.0, zA - EPSILON_MICRO));
                assertFalse(rect.contains(50.0, 128.0, zB + EPSILON_MICRO));
                assertFalse(rect.contains(50.0, yA - EPSILON_MICRO, -100.0));
                assertFalse(rect.contains(50.0, yB + EPSILON_MICRO, -100.0));
            }
        }

        @Test
        @DisplayName("Test degenerate zero-width bounds (points, lines, planes)")
        void testZeroWidthDegenerateBounds() {
            RectangleZone pointZone = new RectangleZone(42.0, 42.0, -99.0, -99.0, 64.0, 64.0);
            assertEquals(42.0, pointZone.getMinX());
            assertEquals(42.0, pointZone.getMaxX());
            assertEquals(-99.0, pointZone.getMinZ());
            assertEquals(-99.0, pointZone.getMaxZ());
            assertEquals(64.0, pointZone.getMinY());
            assertEquals(64.0, pointZone.getMaxY());

            assertTrue(pointZone.contains(42.0, 64.0, -99.0));

            assertFalse(pointZone.contains(42.000001, 64.0, -99.0));
            assertFalse(pointZone.contains(41.999999, 64.0, -99.0));
            assertFalse(pointZone.contains(42.0, 64.000001, -99.0));
            assertFalse(pointZone.contains(42.0, 63.999999, -99.0));
            assertFalse(pointZone.contains(42.0, 64.0, -98.999999));
            assertFalse(pointZone.contains(42.0, 64.0, -99.000001));

            RectangleZone lineZone = new RectangleZone(10.0, 10.0, 20.0, 20.0, -64.0, 320.0);
            assertTrue(lineZone.contains(10.0, 0.0, 20.0));
            assertTrue(lineZone.contains(10.0, -64.0, 20.0));
            assertTrue(lineZone.contains(10.0, 320.0, 20.0));
            assertFalse(lineZone.contains(10.00001, 0.0, 20.0));
            assertFalse(lineZone.contains(10.0, -64.01, 20.0));
        }

        @Test
        @DisplayName("Test 3D Y-axis clamping and partial null bounds")
        void testYAxisClampingAndPartialNulls() {
            RectangleZone rectY = new RectangleZone(0.0, 10.0, 0.0, 10.0, 0.0, 100.0);
            assertTrue(rectY.contains(5.0, 0.0, 5.0), "minY must be inclusive");
            assertTrue(rectY.contains(5.0, 100.0, 5.0), "maxY must be inclusive");
            assertTrue(rectY.contains(5.0, 50.0, 5.0), "intermediate Y must be inside");
            assertFalse(rectY.contains(5.0, -0.000001, 5.0), "Below minY must be outside");
            assertFalse(rectY.contains(5.0, 100.000001, 5.0), "Above maxY must be outside");

            RectangleZone lowerOnly = new RectangleZone(0.0, 10.0, 0.0, 10.0, 50.0, null);
            assertEquals(50.0, lowerOnly.getMinY());
            assertNull(lowerOnly.getMaxY());
            assertTrue(lowerOnly.contains(5.0, 50.0, 5.0));
            assertTrue(lowerOnly.contains(5.0, 1000000.0, 5.0)); // unbounded upper
            assertFalse(lowerOnly.contains(5.0, 49.999, 5.0));

            RectangleZone upperOnly = new RectangleZone(0.0, 10.0, 0.0, 10.0, null, 100.0);
            assertNull(upperOnly.getMinY());
            assertEquals(100.0, upperOnly.getMaxY());
            assertTrue(upperOnly.contains(5.0, -1000000.0, 5.0)); // unbounded lower
            assertTrue(upperOnly.contains(5.0, 100.0, 5.0));
            assertFalse(upperOnly.contains(5.0, 100.001, 5.0));
        }

        @Test
        @DisplayName("Test extreme large coordinates up to 10^12")
        void testExtremeLargeCoordinates() {
            double bigBase = 1_000_000_000_000.0; // 10^12
            RectangleZone bigRect = new RectangleZone(bigBase, bigBase + 1000.0, -bigBase - 1000.0, -bigBase);

            assertTrue(bigRect.contains(bigBase + 500.0, 64.0, -bigBase - 500.0));
            assertTrue(bigRect.contains(bigBase, 64.0, -bigBase));
            assertTrue(bigRect.contains(bigBase + 1000.0, 64.0, -bigBase - 1000.0));

            assertFalse(bigRect.contains(bigBase - 1.0, 64.0, -bigBase - 500.0));
            assertFalse(bigRect.contains(bigBase + 1001.0, 64.0, -bigBase - 500.0));
        }
    }

    @Nested
    @DisplayName("Challenge 3: Benchmark & Zero Memory Allocation")
    class PerformanceAndAllocationChallenge {

        @Test
        @DisplayName("Confirm O(1) execution time on containment lookups (sub-50ns per lookup)")
        void testContainmentExecutionTimeSub50ns() {
            CircleZone circle = new CircleZone(1234.5, -5678.9, 250.0, -64.0, 320.0);
            RectangleZone rect = new RectangleZone(1000.0, 2000.0, -6000.0, -5000.0, -64.0, 320.0);

            Random rng = new Random(42);
            int sampleCount = 1000;
            double[] testX = new double[sampleCount];
            double[] testY = new double[sampleCount];
            double[] testZ = new double[sampleCount];

            for (int i = 0; i < sampleCount; i++) {
                testX[i] = 1000.0 + rng.nextDouble() * 1000.0;
                testY[i] = -100.0 + rng.nextDouble() * 500.0;
                testZ[i] = -6000.0 + rng.nextDouble() * 1000.0;
            }

            int dummy = 0;
            for (int iter = 0; iter < 100_000; iter++) {
                int idx = iter % sampleCount;
                dummy += circle.contains(testX[idx], testY[idx], testZ[idx]) ? 1 : 0;
                dummy += rect.contains(testX[idx], testY[idx], testZ[idx]) ? 1 : 0;
            }

            int iterations = 2_000_000;
            long startCircle = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                int idx = i % sampleCount;
                dummy += circle.contains(testX[idx], testY[idx], testZ[idx]) ? 1 : 0;
            }
            long endCircle = System.nanoTime();
            double circleNsPerOp = (double) (endCircle - startCircle) / iterations;

            long startRect = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                int idx = i % sampleCount;
                dummy += rect.contains(testX[idx], testY[idx], testZ[idx]) ? 1 : 0;
            }
            long endRect = System.nanoTime();
            double rectNsPerOp = (double) (endRect - startRect) / iterations;

            System.out.printf("BENCHMARK: CircleZone.contains: %.2f ns/op, RectangleZone.contains: %.2f ns/op (dummy=%d)%n",
                    circleNsPerOp, rectNsPerOp, dummy);

            assertTrue(circleNsPerOp < 50.0,
                    String.format("CircleZone.contains took %.2f ns/op, expected < 50 ns", circleNsPerOp));
            assertTrue(rectNsPerOp < 50.0,
                    String.format("RectangleZone.contains took %.2f ns/op, expected < 50 ns", rectNsPerOp));
        }

        @Test
        @DisplayName("Confirm ZERO memory allocation on ZoneShape and Zone containment lookups")
        void testZeroMemoryAllocationOnContainment() {
            ThreadMXBean mxBean = ManagementFactory.getThreadMXBean();
            if (!(mxBean instanceof com.sun.management.ThreadMXBean sunBean)) {
                System.out.println("Thread memory allocation measurement not supported by JVM, skipping assertion");
                return;
            }
            if (!sunBean.isThreadAllocatedMemorySupported()) {
                System.out.println("Thread allocated memory is not supported on this thread");
                return;
            }

            CircleZone circle = new CircleZone(0.0, 0.0, 100.0, -64.0, 320.0);
            RectangleZone rect = new RectangleZone(-100.0, 100.0, -100.0, 100.0, -64.0, 320.0);
            Zone zone = new Zone("test_zone", "Test Zone", circle);

            long threadId = Thread.currentThread().threadId();

            int dummy = 0;
            for (int i = 0; i < 200_000; i++) {
                dummy += circle.contains(10.0, 64.0, 10.0) ? 1 : 0;
                dummy += rect.contains(10.0, 64.0, 10.0) ? 1 : 0;
                dummy += zone.contains(10.0, 64.0, 10.0) ? 1 : 0;
            }

            int testIterations = 100_000;
            long allocBeforeCircle = sunBean.getThreadAllocatedBytes(threadId);
            for (int i = 0; i < testIterations; i++) {
                dummy += circle.contains(25.0, 64.0, 25.0) ? 1 : 0;
            }
            long allocAfterCircle = sunBean.getThreadAllocatedBytes(threadId);
            long circleAllocated = allocAfterCircle - allocBeforeCircle;

            long allocBeforeRect = sunBean.getThreadAllocatedBytes(threadId);
            for (int i = 0; i < testIterations; i++) {
                dummy += rect.contains(25.0, 64.0, 25.0) ? 1 : 0;
            }
            long allocAfterRect = sunBean.getThreadAllocatedBytes(threadId);
            long rectAllocated = allocAfterRect - allocBeforeRect;

            long allocBeforeZone = sunBean.getThreadAllocatedBytes(threadId);
            for (int i = 0; i < testIterations; i++) {
                dummy += zone.contains(25.0, 64.0, 25.0) ? 1 : 0;
            }
            long allocAfterZone = sunBean.getThreadAllocatedBytes(threadId);
            long zoneAllocated = allocAfterZone - allocBeforeZone;

            System.out.printf("ALLOCATION: CircleZone: %d bytes, RectangleZone: %d bytes, Zone: %d bytes across %d calls (dummy=%d)%n",
                    circleAllocated, rectAllocated, zoneAllocated, testIterations, dummy);

            assertTrue(circleAllocated < 1024L, "CircleZone.contains must allocate virtually 0 bytes on heap (was " + circleAllocated + ")");
            assertTrue(rectAllocated < 1024L, "RectangleZone.contains must allocate virtually 0 bytes on heap (was " + rectAllocated + ")");
            assertTrue(zoneAllocated < 1024L, "Zone.contains must allocate virtually 0 bytes on heap (was " + zoneAllocated + ")");
        }
    }
}
