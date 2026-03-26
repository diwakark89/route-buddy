package com.thewalkersoft.routebuddy.data.repository

import com.thewalkersoft.routebuddy.data.local.dao.StopDao
import com.thewalkersoft.routebuddy.data.local.entity.StopEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [StopRepository] backed by Room [StopDao].
 *
 * Liskov Substitution: fully satisfies the [StopRepository] contract.
 * Single Responsibility: delegates all persistence to [StopDao].
 */
@Singleton
class StopRepositoryImpl @Inject constructor(
    private val stopDao: StopDao
) : StopRepository {

    override fun getAllStops(): Flow<List<StopEntity>> =
        stopDao.getAllStops()

    override suspend fun insertStop(stop: StopEntity) =
        stopDao.insertStop(stop)

    override suspend fun insertStops(stops: List<StopEntity>) =
        stopDao.insertStops(stops)

    override suspend fun deleteStop(stop: StopEntity) =
        stopDao.deleteStop(stop)

    override suspend fun deleteAllStops() =
        stopDao.deleteAllStops()

    override suspend fun updateOrder(stopId: Int, order: Int) =
        stopDao.updateOrder(stopId, order)

    override suspend fun getStopCount(): Int =
        stopDao.getStopCount()
}

