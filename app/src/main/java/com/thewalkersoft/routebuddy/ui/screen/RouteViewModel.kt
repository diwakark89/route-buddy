package com.thewalkersoft.routebuddy.ui.screen

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thewalkersoft.routebuddy.data.repository.GeocodingRepository
import com.thewalkersoft.routebuddy.data.repository.StopRepository
import com.thewalkersoft.routebuddy.data.repository.UserPreferencesRepository
import com.thewalkersoft.routebuddy.domain.mapper.toPoints
import com.thewalkersoft.routebuddy.domain.mapper.toStopEntities
import com.thewalkersoft.routebuddy.domain.model.Point
import com.thewalkersoft.routebuddy.domain.model.RouteUiState
import com.thewalkersoft.routebuddy.domain.model.RouteUiState.Companion.AVG_DRIVING_SPEED_KMH
import com.thewalkersoft.routebuddy.domain.model.RouteUiState.Companion.MAX_STOPS
import com.thewalkersoft.routebuddy.domain.service.IRouteOptimizer
import com.thewalkersoft.routebuddy.ui.UiCopy
import com.thewalkersoft.routebuddy.ui.event.UiEvent
import com.thewalkersoft.routebuddy.util.ConnectivityObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
 * Dependency Inversion: depends on repository and service abstractions.
 *
 * Covers: #10 (MVVM ViewModel), #12 (10-stop limit), #13 (auto-save), #16 (background thread).
 */
@HiltViewModel
class RouteViewModel @Inject constructor(
    private val stopRepository: StopRepository,
    private val geocodingRepository: GeocodingRepository,
    private val routeOptimizer: IRouteOptimizer,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val connectivityObserver: ConnectivityObserver,
    @param:ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(RouteUiState())
    val uiState: StateFlow<RouteUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    // Undo state for last-stop delete (TASK-015)
    private var undoJob: Job? = null
    private var undoStop: Point? = null

    init {
        loadStops()
        observeConnectivity()
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityObserver.isOnline.collect { isOnline ->
                _uiState.update { it.copy(isOffline = !isOnline) }
            }
        }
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
     * Remove a stop; if it is the last stop show an Undo snackbar (TASK-015).
     */
    fun removeStop(point: Point) {
        viewModelScope.launch {
            val currentStops = _uiState.value.stops
            val updatedStops = currentStops.filter { it.id != point.id }

            if (updatedStops.isEmpty() && currentStops.isNotEmpty()) {
                // Last stop — defer clear with undo window
                undoStop = point
                undoJob?.cancel()
                _events.emit(
                    UiEvent.ShowSnackbarWithAction(
                        message = "Last stop removed.",
                        actionLabel = UiCopy.UNDO_LABEL,
                        onAction = {
                            undoJob?.cancel()
                            viewModelScope.launch {
                                undoStop?.let { stop ->
                                    persistStops(listOf(stop))
                                    undoStop = null
                                }
                            }
                        }
                    )
                )
                undoJob = viewModelScope.launch {
                    delay(4_000)
                    persistStops(emptyList()) // triggers origin clear
                    undoStop = null
                }
            } else {
                persistStops(updatedStops)
            }
        }
    }

    /**
     * Clear all stops immediately and clear origin — no undo (TASK-014).
     */
    fun clearAllStops() {
        viewModelScope.launch {
            undoJob?.cancel()
            undoStop = null
            persistStops(emptyList())
            _events.emit(UiEvent.ShowSnackbar(UiCopy.ORIGIN_CLEARED_MSG))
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
     * Uses resolveOrigin() lazily (TASK-012).
     */
    fun optimizeRoute() {
        viewModelScope.launch {
            val state = _uiState.value
            val origin = resolveOrigin() ?: state.stops.firstOrNull() ?: return@launch
            val stopsToOptimize = if (_uiState.value.origin != null) state.stops
            else state.stops.drop(1)

            if (stopsToOptimize.size <= 1) return@launch

            _uiState.update { it.copy(isOptimizing = true) }

            val optimized = withContext(Dispatchers.Default) {
                routeOptimizer.calculateOptimizedRoute(origin, stopsToOptimize)
            }

            val finalStops = if (_uiState.value.origin != null) optimized
            else listOf(origin) + optimized

            persistStops(finalStops)
            _uiState.update { it.copy(isOptimizing = false) }
        }
    }

    /**
     * Clear the chosen origin point from state and DataStore without affecting stops (REQ-002).
     */
    fun clearOrigin() {
        viewModelScope.launch {
            _uiState.update { it.copy(origin = null) }
            userPreferencesRepository.clearOrigin()
        }
    }

    /**
     * Set the user's chosen origin point and persist it (TASK-010).
     */
    fun setOrigin(origin: Point) {
        viewModelScope.launch {
            _uiState.update { it.copy(origin = origin) }
            userPreferencesRepository.saveOrigin(origin)
        }
    }

    /**
     * Public suspend wrapper for navigation — resolves origin lazily (TASK-030).
     */
    suspend fun resolveOriginForNavigation(): Point? = resolveOrigin()

    /**
     * Request GPS as the origin directly (e.g. from "Use my current location" in picker).
     */
    fun requestCurrentLocationAsOrigin() {
        viewModelScope.launch {
            val point = getGpsLocation()
            if (point != null) {
                setOrigin(point)
                _uiState.update { it.copy(isStartPickerOpen = false) }
            }
        }
    }

    // ── Start-picker isolated search (TASK-009) ──────────────────────────

    fun updateStartSearchQuery(query: String) {
        _uiState.update { it.copy(startSearchQuery = query) }
    }

    fun searchStartAddress(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isStartSearching = true, startSearchQuery = query) }
            geocodingRepository.searchAddress(query)
                .onSuccess { points ->
                    _uiState.update { it.copy(startSearchResults = points, isStartSearching = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(startSearchResults = emptyList(), isStartSearching = false) }
                    _events.emit(UiEvent.ShowSnackbar(UiCopy.START_LOOKUP_FAILED_MSG))
                    // TASK-027: auto-attempt GPS after geocoding failure
                    resolveOrigin()
                }
        }
    }

    fun clearStartSearch() {
        _uiState.update { it.copy(startSearchQuery = "", startSearchResults = emptyList()) }
    }

    fun setStartPickerOpen(isOpen: Boolean) {
        _uiState.update { it.copy(isStartPickerOpen = isOpen) }
    }

    // ── Stop search state ───────────────────────────────────────────────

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
     * Lazy origin resolver (TASK-011):
     * 1. In-memory origin → return immediately.
     * 2. Persisted DataStore origin → restore in-memory + return.
     * 3. GPS last-known → build Point("Current Location") + return.
     * 4. Emit appropriate UiCopy snackbar and return null.
     */
    private suspend fun resolveOrigin(): Point? {
        // 1. In-memory
        _uiState.value.origin?.let { return it }

        // 2. Persisted
        userPreferencesRepository.getOrigin()?.let { persisted ->
            _uiState.update { it.copy(origin = persisted) }
            return persisted
        }

        // 3. GPS
        return getGpsLocation()
    }

    /**
     * Attempt to get last-known GPS / network location (TASK-024 to TASK-026).
     */
    private suspend fun getGpsLocation(): Point? {
        val hasFine = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            _events.emit(UiEvent.ShowSnackbar(UiCopy.PERMISSION_DENIED_MSG))
            return null
        }

        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        @Suppress("MissingPermission")
        val location = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

        return if (location != null) {
            Point(lat = location.latitude, lng = location.longitude, label = "Current Location")
        } else {
            _events.emit(UiEvent.ShowSnackbar(UiCopy.LOCATION_UNAVAILABLE_MSG))
            null
        }
    }

    /**
     * Persist the current stop list to Room, recompute route metrics (#13).
     * If stops list becomes empty, immediately clear origin (TASK-013).
     */
    private suspend fun persistStops(stops: List<Point>) {
        stopRepository.deleteAllStops()
        stopRepository.insertStops(stops.toStopEntities())
        if (stops.isEmpty()) {
            _uiState.update { it.copy(origin = null) }
            userPreferencesRepository.clearOrigin()
        }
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

