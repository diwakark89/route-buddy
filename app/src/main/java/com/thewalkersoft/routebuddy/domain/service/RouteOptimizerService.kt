package com.thewalkersoft.routebuddy.domain.service

import com.thewalkersoft.routebuddy.domain.model.Point
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Nearest Neighbor heuristic implementation of [IRouteOptimizer].
 *
 * Single Responsibility: route sequencing logic only.
 * Liskov Substitution: can replace any [IRouteOptimizer] without breaking callers.
 *
 * Performance target (#26): < 100 ms for 10 stops on a mid-range device.
 * The Nearest Neighbor algorithm runs in O(n²) — trivial for n ≤ 10.
 */
@Singleton
class RouteOptimizerService @Inject constructor() : IRouteOptimizer {

    companion object {
        /** Mean radius of the Earth in kilometers. */
        private const val EARTH_RADIUS_KM = 6_371.0
    }

    /**
     * Nearest Neighbor heuristic:
     * 1. Start at [origin].
     * 2. Pick the closest unvisited stop.
     * 3. Move to that stop; repeat until all stops are visited.
     */
    override fun calculateOptimizedRoute(origin: Point, stops: List<Point>): List<Point> {
        if (stops.size <= 1) return stops

        val remaining = stops.toMutableList()
        val optimized = mutableListOf<Point>()
        var current = origin

        while (remaining.isNotEmpty()) {
            val nearest = remaining.minBy { calculateHaversineDistance(current, it) }
            optimized.add(nearest)
            remaining.remove(nearest)
            current = nearest
        }

        return optimized
    }

    /**
     * Haversine formula for great-circle distance between two lat/lng points.
     *
     * @return Distance in kilometers.
     */
    override fun calculateHaversineDistance(p1: Point, p2: Point): Double {
        val dLat = Math.toRadians(p2.lat - p1.lat)
        val dLng = Math.toRadians(p2.lng - p1.lng)

        val lat1Rad = Math.toRadians(p1.lat)
        val lat2Rad = Math.toRadians(p2.lat)

        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1Rad) * cos(lat2Rad) *
                sin(dLng / 2) * sin(dLng / 2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return EARTH_RADIUS_KM * c
    }

    /**
     * Computes total route distance for a given ordered list of points.
     *
     * @param origin Starting point.
     * @param orderedStops Stops in visit order.
     * @return Total distance in kilometers.
     */
    override fun calculateTotalDistance(origin: Point, orderedStops: List<Point>): Double {
        if (orderedStops.isEmpty()) return 0.0

        var total = calculateHaversineDistance(origin, orderedStops.first())
        for (i in 0 until orderedStops.size - 1) {
            total += calculateHaversineDistance(orderedStops[i], orderedStops[i + 1])
        }
        return total
    }
}

