package com.thewalkersoft.routebuddy.ui.screen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.thewalkersoft.routebuddy.data.repository.UserPreferencesRepository
import com.thewalkersoft.routebuddy.ui.component.AddressSearchBar
import com.thewalkersoft.routebuddy.ui.component.ContextualTooltip
import com.thewalkersoft.routebuddy.ui.component.MapSection
import com.thewalkersoft.routebuddy.ui.component.RouteSummary
import com.thewalkersoft.routebuddy.ui.component.StartLocationListItem
import com.thewalkersoft.routebuddy.ui.component.StopListItem
import com.thewalkersoft.routebuddy.ui.event.UiEvent
import com.thewalkersoft.routebuddy.util.NavigationHelper
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Main screen composable integrating all UI components (#17–#21, #24, #25, #29).
 *
 * Layout hierarchy:
 *   BottomSheetScaffold
 *   ├── sheetContent: RouteSummary (collapsed) + LazyColumn of stops (expanded)
 *   └── content: MapSection + AddressSearchBar overlay + FAB
 *   Modal start-picker sheet when isStartPickerOpen == true (TASK-020)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    userPreferencesRepository: UserPreferencesRepository,
    viewModel: RouteViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // ── FTUE: onboarding on first launch (#22, #23) ─────────────────
    val isFirstLaunch by userPreferencesRepository.isFirstLaunch.collectAsState(initial = false)
    var showOnboarding by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isFirstLaunch) {
        if (isFirstLaunch) showOnboarding = true
    }

    if (showOnboarding) {
        OnboardingSheet(
            onDismiss = {
                showOnboarding = false
                scope.launch {
                    userPreferencesRepository.setOnboardingComplete()
                }
            }
        )
    }

    // ── One-shot UI events → Snackbar (#25, TASK-017) ───────────────
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.ShowToast -> {
                    android.widget.Toast.makeText(context, event.message, android.widget.Toast.LENGTH_SHORT).show()
                }
                is UiEvent.Navigate -> { /* handled by NavHost if added */ }
                // TASK-017: action snackbar with undo support
                is UiEvent.ShowSnackbarWithAction -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        event.onAction()
                    }
                }
            }
        }
    }

    // ── Runtime location permission (#33 sub-task, #36) ─────────────
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* permissions result handled if needed */ }

    LaunchedEffect(Unit) {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // ── Drag-reorder state — sh.calvin.reorderable (REQ-001, CON-001) ──
    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // CON-001: origin row occupies visual index 0 when present; subtract offset
        // so indices map to uiState.stops (0-based).
        val offset = if (uiState.origin != null) 1 else 0
        val fromIdx = (from.index - offset).coerceAtLeast(0)
        val toIdx = (to.index - offset).coerceAtLeast(0)
        if (fromIdx in uiState.stops.indices && toIdx in uiState.stops.indices) {
            viewModel.reorderStops(fromIdx, toIdx)
        }
    }

    // ── BottomSheetScaffold layout (#19) ────────────────────────────
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded
        )
    )

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        sheetPeekHeight = 120.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetShadowElevation = 8.dp,
        sheetDragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        },
        sheetContent = {
            // Collapsed: Route summary + Set Start + Optimize (#21, TASK-023)
            RouteSummary(
                totalDistanceKm = uiState.totalDistanceKm,
                estimatedTimeMinutes = uiState.estimatedTimeMinutes,
                stopCount = uiState.stops.size,
                isOptimizing = uiState.isOptimizing,
                onOptimize = { viewModel.optimizeRoute() },
                onSetStart = { viewModel.setStartPickerOpen(true) },
                originLabel = uiState.origin?.label
            )

            // Expanded: origin row (0) + stop list with drag-to-reorder (REQ-001, REQ-002)
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxWidth()
            ) {
                // TASK-051: origin row — index 0, non-draggable, has clear button
                if (uiState.origin != null) {
                    item(key = "origin") {
                        StartLocationListItem(
                            point = uiState.origin!!,
                            onClearStart = { viewModel.clearOrigin() }
                        )
                    }
                }

                // TASK-052: stop rows — wrapped in ReorderableItem for spring-physics drag
                itemsIndexed(
                    items = uiState.stops,
                    key = { _, point -> point.id }
                ) { index, point ->
                    ReorderableItem(reorderState, key = point.id) { isDragging ->
                        StopListItem(
                            point = point,
                            displayIndex = index + 1,
                            onDelete = { viewModel.removeStop(it) },
                            isDragging = isDragging,
                            modifier = Modifier.longPressDraggableHandle()
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── Map base layer (#18) ────────────────────────────────
            MapSection(
                stops = uiState.stops,
                modifier = Modifier.fillMaxSize()
            )

            // ── Search bar overlay (#17) ────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            ) {
                AddressSearchBar(
                    query = uiState.searchQuery,
                    results = uiState.searchResults,
                    isSearching = uiState.isSearching,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    onSearch = { viewModel.searchAddress(it) },
                    onResultSelect = { point ->
                        viewModel.addStop(point)
                        viewModel.clearSearch()
                    },
                    onClear = { viewModel.clearSearch() }
                )

                Spacer(modifier = Modifier.height(4.dp))

                // ── Contextual tooltip (#24) ────────────────────────
                ContextualTooltip(stopCount = uiState.stops.size)
            }

            // ── Start Navigation FAB (#20, TASK-030) ────────────────
            AnimatedVisibility(
                visible = uiState.canNavigate,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        scope.launch {
                            // TASK-030: resolve origin lazily before launching navigation
                            val origin = viewModel.resolveOriginForNavigation()
                            NavigationHelper.startNavigation(context, uiState.stops, origin)
                        }
                    },
                    icon = { Icon(Icons.Default.Navigation, contentDescription = null) },
                    text = { Text("Start Navigation") },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            }
        }
    }

    // ── Start-picker modal bottom sheet (TASK-020) ───────────────────
    if (uiState.isStartPickerOpen) {
        val pickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var startExpanded by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = {
                viewModel.setStartPickerOpen(false)
                viewModel.clearStartSearch()
            },
            sheetState = pickerSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Set Start Point",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // DockedSearchBar wired to start-search state (TASK-020)
                DockedSearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = uiState.startSearchQuery,
                            onQueryChange = { q ->
                                viewModel.updateStartSearchQuery(q)
                                startExpanded = q.isNotBlank()
                            },
                            onSearch = { q ->
                                viewModel.searchStartAddress(q)
                                startExpanded = true
                            },
                            expanded = startExpanded,
                            onExpandedChange = { startExpanded = it },
                            placeholder = { Text("Search start address…") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") }
                        )
                    },
                    expanded = startExpanded && (uiState.startSearchResults.isNotEmpty() || uiState.isStartSearching),
                    onExpandedChange = { startExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isStartSearching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    } else {
                        LazyColumn {
                            items(uiState.startSearchResults, key = { "${it.lat},${it.lng}" }) { point ->
                                ListItem(
                                    headlineContent = {
                                        Text(point.label, style = MaterialTheme.typography.bodyMedium)
                                    },
                                    modifier = Modifier.clickable {
                                        // TASK-021: select result → set origin, close picker, clear search
                                        viewModel.setOrigin(point)
                                        viewModel.setStartPickerOpen(false)
                                        viewModel.clearStartSearch()
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // TASK-022: "Use my current location" row
                ListItem(
                    headlineContent = {
                        Text(
                            "Use my current location",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = "Use current location",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.clickable {
                        viewModel.requestCurrentLocationAsOrigin()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

