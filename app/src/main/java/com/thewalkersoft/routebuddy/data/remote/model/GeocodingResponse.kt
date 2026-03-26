package com.thewalkersoft.routebuddy.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * LocationIQ geocoding API response item.
 *
 * Single Responsibility: JSON deserialization model only.
 */
@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    @Json(name = "place_id") val placeId: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "lat") val latitude: String,
    @Json(name = "lon") val longitude: String
)

