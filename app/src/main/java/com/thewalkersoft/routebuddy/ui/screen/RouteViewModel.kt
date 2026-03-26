package com.thewalkersoft.routebuddy.ui.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thewalkersoft.routebuddy.data.repository.GeocodingRepository
import com.thewalkersoft.routebuddy.data.repository.StopRepository
import com.thewalkersoft.routebuddy.domain.mapper.toPoints
import com.thewalkersoft.routebuddy.domain.mapper.toStopEntities
import com.thewalkersoft.routebuddy.domain.model.Point
import com.thewalkersoft.routebuddy.domain.model.RouteUiState
import com.thewalkersoft.routebuddy.domain.model.RouteUiState.Companion.AVG_DRIVING_SPEED_KMH
import com.thewalkersoft.routebuddy.domain.model.RouteUiState.Companion.MAX_STOPS
import com.thewalkersoft.routebuddy.domain.service.IRouteOptimizer
import com.thewalkersoft.routebuddy.ui.event.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * ViewModel for the main route screen.
 *
 * Single Responsibility: orchestrates UI state for the route screen.
 * Dependency Inversion: depends on [StopRepository] and [IRouteOptimizer] abstractions.
 *
 * Covers: #10 (MVVM ViewModel), #12 (10-stop limit), #13 (auto-save), #16 (background thread).
 */
@HiltViewModel
class RouteViewModel @Inject constructor(
    private val stopRepository: StopRepository,
    private val geocodingRepository: GeocodingRepository,
    private val routeOptimizer: IRouteOptimizer
) : ViewModel() {

    private val _uiState = MutableStateFlow(RouteUiState())
    val uiState: StateFlow<RouteUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        loadStops()
    }

    // ── Stop management ─────────────────────────────────────────────────

    /**
     * Load persisted stops from Room on startup (#13).
     */
    private fun loadStops() {
        viewModelScope.launch {
            stopRepository.getAllStops().collect { entities ->
                val points = entities.toPoints()
                _uiState.update { state ->
                    state.copy(
                        stops = points,
                        totalDistanceKm = computeTotalDistance(state.origin, points),
                        estimatedTimeMinutes = computeEstimatedTime(state.origin, points)
                    )
                }
            }
        }
    }

    /**
     * Add a new stop to the route (#12 — 10-stop guard, #13 — auto-persist).
     */
    fun addStop(point: Point) {
        viewModelScope.launch {
            val currentStops = _uiState.value.stops
            if (currentStops.size >= MAX_STOPS) {
                _events.emit(
                    UiEvent.ShowSnackbar(
                        "You've reached the $MAX_STOPS-stop limit. Delete a stop to add a new one."
                    )
                )
                return@launch
            }
            val newStop = point.copy(id = 0) // let Room auto-generate ID
            val updatedStops = currentStops + newStop
            persistStops(updatedStops)
        }
    }

    /**
     * Remove a stop from the route.
     */
    fun removeStop(point: Point) {
        viewModelScope.launch {
            val updatedStops = _uiState.value.stops.filter { it.id != point.id }
            persistStops(updatedStops)
        }
    }

    /**
     * Reorder stops after a drag-and-drop operation.
     */
    fun reorderStops(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            val mutable = _uiState.value.stops.toMutableList()
            if (fromIndex in mutable.indices && toIndex in mutable.indices) {
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                persistStops(mutable)
            }
        }
    }

    // ── Route optimization ──────────────────────────────────────────────

    /**
     * Run Nearest Neighbor optimization on a background thread (#16).
     * Uses the first stop as origin if no explicit origin is set.
     */
    fun optimizeRoute() {
        viewModelScope.launch {
            val state = _uiState.value
            val origin = state.origin ?: state.stops.firstOrNull() ?: return@launch
            val stopsToOptimize = if (state.origin != null) state.stops
            else state.stops.drop(1)

            if (stopsToOptimize.size <= 1) return@launch

            _uiState.update { it.copy(isOptimizing = true) }

            val optimized = withContext(Dispatchers.Default) {
                routeOptimizer.calculateOptimizedRoute(origin, stopsToOptimize)
            }

            val finalStops = if (state.origin != null) optimized
            else listOf(origin) + optimized

            persistStops(finalStops)
            _uiState.update { it.copy(isOptimizing = false) }
        }
    }

    /**
     * Set the user's current location as route origin.
     */
    fun setOrigin(origin: Point) {
        _uiState.update { it.copy(origin = origin) }
    }

    // ── Search state ────────────────────────────────────────────────────

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateSearchResults(results: List<Point>) {
        _uiState.update { it.copy(searchResults = results, isSearching = false) }
    }

    fun setSearching(isSearching: Boolean) {
        _uiState.update { it.copy(isSearching = isSearching) }
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList()) }
    }

    /**
     * Geocode an address query via LocationIQ (#11).
     */
    fun searchAddress(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchQuery = query) }
            geocodingRepository.searchAddress(query)
                .onSuccess { points ->
                    _uiState.update { it.copy(searchResults = points, isSearching = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
                    _events.emit(UiEvent.ShowSnackbar("Search failed: ${error.localizedMessage}"))
                }
        }
    }

    // ── Private helpers ─────────────────────────────────────────────────

    /**
     * Persist the current stop list to Room and recompute route metrics (#13).
     */
    private suspend fun persistStops(stops: List<Point>) {
        stopRepository.deleteAllStops()
        stopRepository.insertStops(stops.toStopEntities())
    }

    private fun computeTotalDistance(origin: Point?, stops: List<Point>): Double {
        if (stops.size < 2) return 0.0
        val start = origin ?: stops.first()
        val route = if (origin != null) stops else stops.drop(1)
        return routeOptimizer.calculateTotalDistance(start, route)
    }

    private fun computeEstimatedTime(origin: Point?, stops: List<Point>): Int {
        val distKm = computeTotalDistance(origin, stops)
        if (distKm <= 0.0) return 0
        return ((distKm / AVG_DRIVING_SPEED_KMH) * 60).roundToInt()
    }
}

