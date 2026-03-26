package com.thewalkersoft.routebuddy.data.remote.api

import com.thewalkersoft.routebuddy.data.remote.model.GeocodingResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for LocationIQ Geocoding API.
 *
 * Interface Segregation: only geocoding-related endpoints.
 * Single outbound network call — compliant with NFR-2 (#27).
 */
interface GeocodingApi {

    /**
     * Forward geocoding: convert address text to lat/lng.
     *
     * LocationIQ free tier: 5,000 requests/day, 2 requests/second.
     */
    @GET("v1/search")
    suspend fun search(
        @Query("key") apiKey: String,
        @Query("q") query: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 5,
        @Query("addressdetails") addressDetails: Int = 1
    ): List<GeocodingResponse>
}

