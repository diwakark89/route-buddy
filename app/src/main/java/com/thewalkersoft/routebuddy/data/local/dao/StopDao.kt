package com.thewalkersoft.routebuddy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.thewalkersoft.routebuddy.data.local.entity.StopEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [StopEntity].
 *
 * Interface Segregation: focused exclusively on Stop CRUD operations.
 * All write operations are suspend (coroutine-friendly); reads return Flow for reactivity.
 */
@Dao
interface StopDao {

    @Query("SELECT * FROM stops ORDER BY sequenceOrder ASC")
    fun getAllStops(): Flow<List<StopEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStop(stop: StopEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStops(stops: List<StopEntity>)

    @Delete
    suspend fun deleteStop(stop: StopEntity)

    @Query("DELETE FROM stops")
    suspend fun deleteAllStops()

    @Query("UPDATE stops SET sequenceOrder = :order WHERE id = :stopId")
    suspend fun updateOrder(stopId: Int, order: Int)

    @Query("SELECT COUNT(*) FROM stops")
    suspend fun getStopCount(): Int
}

