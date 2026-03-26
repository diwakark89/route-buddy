package com.thewalkersoft.routebuddy.data.repository

import com.thewalkersoft.routebuddy.BuildConfig
import com.thewalkersoft.routebuddy.data.remote.api.GeocodingApi
import com.thewalkersoft.routebuddy.domain.model.Point
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [GeocodingRepository] using LocationIQ API.
 *
 * Single Responsibility: maps network responses to domain [Point] objects.
 * Liskov Substitution: fully satisfies [GeocodingRepository] contract.
 *
 * Error handling:
 * - Network failures → wrapped in [Result.failure]
 * - Rate limit (HTTP 429) → handled by [RateLimitInterceptor] at OkHttp level
 * - Invalid responses → caught and returned as failure
 */
@Singleton
class GeocodingRepositoryImpl @Inject constructor(
    private val geocodingApi: GeocodingApi
) : GeocodingRepository {

    override suspend fun searchAddress(query: String): Result<List<Point>> {
        return try {
            val responses = geocodingApi.search(
                apiKey = BuildConfig.LOCATIONIQ_API_KEY,
                query = query
            )
            val points = responses.map { response ->
                Point(
                    lat = response.latitude.toDouble(),
                    lng = response.longitude.toDouble(),
                    label = response.displayName
                )
            }
            Result.success(points)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

