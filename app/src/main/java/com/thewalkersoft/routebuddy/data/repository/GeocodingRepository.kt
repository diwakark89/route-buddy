package com.thewalkersoft.routebuddy.data.repository

import com.thewalkersoft.routebuddy.domain.model.Point

/**
 * Repository contract for geocoding operations.
 *
 * Dependency Inversion: consumers depend on this abstraction.
 * Interface Segregation: scoped to geocoding only — separate from stop persistence.
 */
interface GeocodingRepository {

    /**
     * Forward geocode an address string to a list of candidate [Point]s.
     *
     * @param query Address or place name to search.
     * @return List of matching points, or empty on failure.
     */
    suspend fun searchAddress(query: String): Result<List<Point>>
}

