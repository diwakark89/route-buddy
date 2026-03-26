package com.thewalkersoft.routebuddy.data.repository

import com.thewalkersoft.routebuddy.data.local.entity.StopEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for Stop persistence.
 *
 * Dependency Inversion: consumers depend on this abstraction, not on Room DAO directly.
 * Interface Segregation: scoped to stop-management operations only.
 */
interface StopRepository {

    /** Reactive stream of all stops ordered by [StopEntity.sequenceOrder]. */
    fun getAllStops(): Flow<List<StopEntity>>

    /** Insert or replace a single stop. */
    suspend fun insertStop(stop: StopEntity)

    /** Batch insert or replace stops. */
    suspend fun insertStops(stops: List<StopEntity>)

    /** Delete a specific stop. */
    suspend fun deleteStop(stop: StopEntity)

    /** Delete all stops (clear route). */
    suspend fun deleteAllStops()

    /** Update the sequence order for a given stop. */
    suspend fun updateOrder(stopId: Int, order: Int)

    /** Current number of stops stored. */
    suspend fun getStopCount(): Int
}

