package com.thewalkersoft.routebuddy.domain.service

import com.thewalkersoft.routebuddy.domain.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [RouteOptimizerService].
 *
 * Validates:
 * - Haversine distance accuracy (#15)
 * - Nearest Neighbor ordering correctness (#14)
 * - Performance < 100ms for 10 stops (#26)
 */
class RouteOptimizerServiceTest {

    private lateinit var optimizer: RouteOptimizerService

    @Before
    fun setup() {
        optimizer = RouteOptimizerService()
    }

    // ── Haversine distance tests ────────────────────────────────────────

    @Test
    fun `haversine distance between same point is zero`() {
        val point = Point(lat = 40.7128, lng = -74.0060, label = "NYC")
        val distance = optimizer.calculateHaversineDistance(point, point)
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `haversine distance NYC to LA is approximately 3944 km`() {
        val nyc = Point(lat = 40.7128, lng = -74.0060, label = "NYC")
        val la = Point(lat = 34.0522, lng = -118.2437, label = "LA")
        val distance = optimizer.calculateHaversineDistance(nyc, la)
        // Known great-circle distance: ~3,944 km
        assertEquals(3944.0, distance, 50.0)
    }

    @Test
    fun `haversine distance London to Paris is approximately 344 km`() {
        val london = Point(lat = 51.5074, lng = -0.1278, label = "London")
        val paris = Point(lat = 48.8566, lng = 2.3522, label = "Paris")
        val distance = optimizer.calculateHaversineDistance(london, paris)
        // Known great-circle distance: ~344 km
        assertEquals(344.0, distance, 10.0)
    }

    // ── Nearest Neighbor optimization tests ─────────────────────────────

    @Test
    fun `optimize with empty list returns empty`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        val result = optimizer.calculateOptimizedRoute(origin, emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `optimize with single stop returns that stop`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        val stop = Point(id = 1, lat = 1.0, lng = 1.0, label = "A")
        val result = optimizer.calculateOptimizedRoute(origin, listOf(stop))
        assertEquals(1, result.size)
        assertEquals(stop, result[0])
    }

    @Test
    fun `optimize with 2 stops picks nearest first`() {
        val origin = Point(lat = 0.0, lng = 0.0, label = "Origin")
        val far = Point(id = 1, lat = 10.0, lng = 10.0, label = "Far")
        val near = Point(id = 2, lat = 1.0, lng = 1.0, label = "Near")

        val result = optimizer.calculateOptimizedRoute(origin, listOf(far, near))
        assertEquals(near, result[0])
        assertEquals(far, result[1])
    }

    @Test
    fun `optimize with 5 stops produces valid nearest neighbor sequence`() {
        val origin = Point(lat = 0.0, lng = 0.0, label = "Origin")
        val stops = listOf(
            Point(id = 1, lat = 5.0, lng = 5.0, label = "E"),
            Point(id = 2, lat = 1.0, lng = 1.0, label = "A"),
            Point(id = 3, lat = 3.0, lng = 3.0, label = "C"),
            Point(id = 4, lat = 2.0, lng = 2.0, label = "B"),
            Point(id = 5, lat = 4.0, lng = 4.0, label = "D")
        )

        val result = optimizer.calculateOptimizedRoute(origin, stops)

        // Nearest Neighbor from (0,0): A(1,1) → B(2,2) → C(3,3) → D(4,4) → E(5,5)
        assertEquals(5, result.size)
        assertEquals("A", result[0].label)
        assertEquals("B", result[1].label)
        assertEquals("C", result[2].label)
        assertEquals("D", result[3].label)
        assertEquals("E", result[4].label)
    }

    @Test
    fun `optimize preserves all input stops`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        val stops = (1..10).map {
            Point(id = it, lat = it.toDouble(), lng = it.toDouble(), label = "Stop$it")
        }
        val result = optimizer.calculateOptimizedRoute(origin, stops)
        assertEquals(stops.size, result.size)
        assertEquals(stops.map { it.id }.toSet(), result.map { it.id }.toSet())
    }

    // ── Performance benchmark (#26) ─────────────────────────────────────

    @Test
    fun `optimize 10 stops completes within 100 ms`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        val stops = (1..10).map {
            Point(
                id = it,
                lat = it * 3.5,
                lng = it * -2.7,
                label = "Stop$it"
            )
        }

        val startTime = System.currentTimeMillis()
        optimizer.calculateOptimizedRoute(origin, stops)
        val elapsed = System.currentTimeMillis() - startTime

        assertTrue("Optimization took ${elapsed}ms, expected < 100ms", elapsed < 100)
    }

    // ── Total distance tests ────────────────────────────────────────────

    @Test
    fun `total distance of empty route is zero`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        assertEquals(0.0, optimizer.calculateTotalDistance(origin, emptyList()), 0.001)
    }

    @Test
    fun `total distance with single stop equals origin-to-stop distance`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        val stop = Point(lat = 1.0, lng = 1.0)
        val expected = optimizer.calculateHaversineDistance(origin, stop)
        assertEquals(expected, optimizer.calculateTotalDistance(origin, listOf(stop)), 0.001)
    }

    @Test
    fun `total distance sums all segments`() {
        val origin = Point(lat = 0.0, lng = 0.0)
        val a = Point(lat = 1.0, lng = 0.0)
        val b = Point(lat = 2.0, lng = 0.0)

        val expected = optimizer.calculateHaversineDistance(origin, a) +
                optimizer.calculateHaversineDistance(a, b)

        assertEquals(expected, optimizer.calculateTotalDistance(origin, listOf(a, b)), 0.001)
    }
}

