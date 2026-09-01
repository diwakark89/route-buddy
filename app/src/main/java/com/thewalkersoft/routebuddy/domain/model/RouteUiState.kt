package com.thewalkersoft.routebuddy.domain.model

/**
 * Immutable UI state for the main route screen.
 *
 * Single Responsibility: represents the complete screen state snapshot.
 */
data class RouteUiState(
    val stops: List<Point> = emptyList(),
    val isOptimizing: Boolean = false,
    val totalDistanceKm: Double = 0.0,
    val estimatedTimeMinutes: Int = 0,
    val searchQuery: String = "",
    val searchResults: List<Point> = emptyList(),
    val isSearching: Boolean = false,
    val origin: Point? = null,
    // ── Start-picker isolated state (TASK-008) ───────────────────────
    val startSearchQuery: String = "",
    val startSearchResults: List<Point> = emptyList(),
    val isStartSearching: Boolean = false,
    val isStartPickerOpen: Boolean = false,
    val isOffline: Boolean = false
) {
    /** Whether the route has enough stops to navigate. */
    val canNavigate: Boolean get() = stops.size >= 2

    /** Whether the 10-stop limit has been reached. */
    val isAtStopLimit: Boolean get() = stops.size >= MAX_STOPS

    companion object {
        const val MAX_STOPS = 10

        /** Average driving speed assumption for time estimation (km/h). */
        const val AVG_DRIVING_SPEED_KMH = 40.0
    }
}

