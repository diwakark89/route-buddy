package com.thewalkersoft.routebuddy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a single stop in the user's route.
 *
 * Single Responsibility: purely a data-persistence concern — no business logic.
 */
@Entity(tableName = "stops")
data class StopEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val addressName: String,
    val latitude: Double,
    val longitude: Double,
    val sequenceOrder: Int
)

