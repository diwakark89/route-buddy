package com.thewalkersoft.routebuddy.domain.model

/**
 * Domain model representing a geographic point on the route.
 *
 * Decoupled from Room [StopEntity] — pure domain concern.
 * Used by [RouteOptimizerService], ViewModels, and UI layer.
 */
data class Point(
    val id: Int = 0,
    val lat: Double,
    val lng: Double,
    val label: String = ""
)

