package com.thewalkersoft.routebuddy.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.thewalkersoft.routebuddy.data.local.dao.StopDao
import com.thewalkersoft.routebuddy.data.local.entity.StopEntity

/**
 * Room database for RouteBuddy.
 *
 * Single Responsibility: database schema definition and DAO access only.
 * Open/Closed: new entities/DAOs can be added without modifying existing code.
 */
@Database(
    entities = [StopEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stopDao(): StopDao
}

