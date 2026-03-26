package com.thewalkersoft.routebuddy.domain.service

import com.thewalkersoft.routebuddy.domain.model.Point

/**
 * Abstraction for route optimization strategies.
 *
 * Open/Closed: new algorithms (e.g., 2-opt, genetic) can be added as new implementations.
 * Dependency Inversion: consumers depend on this interface, not on a concrete algorithm.
 */
interface IRouteOptimizer {

    /**
     * Returns an optimized ordering of [stops] starting from [origin].
     *
     * @param origin The user's starting point (not included in the returned list).
     * @param stops  Unordered list of stops to visit.
     * @return Stops reordered for minimum total travel distance.
     */
    fun calculateOptimizedRoute(origin: Point, stops: List<Point>): List<Point>

    /**
     * Calculates the great-circle distance between two geographic points using the Haversine formula.
     *
     * @return Distance in kilometers.
     */
    fun calculateHaversineDistance(p1: Point, p2: Point): Double

    /**
     * Computes total route distance for a given ordered list of points.
     *
     * @param origin Starting point.
     * @param orderedStops Stops in visit order.
     * @return Total distance in kilometers.
     */
    fun calculateTotalDistance(origin: Point, orderedStops: List<Point>): Double
}

