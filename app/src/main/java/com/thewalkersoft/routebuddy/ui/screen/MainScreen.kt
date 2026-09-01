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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.thewalkersoft.routebuddy.data.repository.UserPreferencesRepository
import com.thewalkersoft.routebuddy.ui.component.AddressSearchBar
import com.thewalkersoft.routebuddy.ui.component.ContextualTooltip
import com.thewalkersoft.routebuddy.ui.component.EmptyStateView
import com.thewalkersoft.routebuddy.ui.component.MapFloatingControls
import com.thewalkersoft.routebuddy.ui.component.MapSection
import com.thewalkersoft.routebuddy.ui.component.OfflineBanner
import com.thewalkersoft.routebuddy.ui.component.RouteSummary
import com.thewalkersoft.routebuddy.ui.component.StartLocationListItem
import com.thewalkersoft.routebuddy.ui.component.StopListItem
import com.thewalkersoft.routebuddy.ui.event.UiEvent
import com.thewalkersoft.routebuddy.util.NavigationHelper
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Main screen composable integrating all modernized UI components (#17–#21, #24, #25, #29).
 *
 * Layout hierarchy:
 *   BottomSheetScaffold
 *   ├── sheetContent: RouteSummary (collapsed) + Stop List / EmptyStateView (expanded)
 *   └── content: MapSection + AddressSearchBar overlay + MapFloatingControls + Navigation FAB
 *   Modal start-picker sheet when isStartPickerOpen == true (TASK-020)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    userPreferencesRepository: UserPreferencesRepository,
    viewModel: RouteViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var recenterTrigger by remember { mutableIntStateOf(0) }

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
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
        sheetPeekHeight = 140.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetShadowElevation = 12.dp,
        sheetDragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                width = 36.dp,
                height = 4.dp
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

            if (uiState.stops.isEmpty() && uiState.origin == null) {
                // Empty State when no stops or start point exist
                EmptyStateView(
                    onSetStartClick = { viewModel.setStartPickerOpen(true) },
                    onUseCurrentLocationClick = { viewModel.requestCurrentLocationAsOrigin() }
                )
            } else {
                // Expanded: origin row (0) + connected route timeline stop list
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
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

                    // TASK-052: stop rows — wrapped in ReorderableItem for connected timeline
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
                                isLastStop = (index == uiState.stops.size - 1),
                                modifier = Modifier.longPressDraggableHandle()
                            )
                        }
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
                recenterTrigger = recenterTrigger,
                modifier = Modifier.fillMaxSize()
            )

            // ── Search bar & tooltip overlay (#17, #24) ─────────────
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

                // ── Offline Warning Banner ──────────────────────────
                OfflineBanner(isOffline = uiState.isOffline)

                Spacer(modifier = Modifier.height(2.dp))

                // ── Contextual tooltip (#24) ────────────────────────
                ContextualTooltip(stopCount = uiState.stops.size)
            }

            // ── Map floating utility buttons (Fit Route & Clear) ────
            MapFloatingControls(
                hasStops = uiState.stops.isNotEmpty(),
                onFitRoute = { recenterTrigger++ },
                onClearRoute = { viewModel.clearAllStops() },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
            )

            // ── Start Navigation Extended FAB (#20, TASK-030) ───────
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
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            // TASK-030: resolve origin lazily before launching navigation
                            val origin = viewModel.resolveOriginForNavigation()
                            NavigationHelper.startNavigation(context, uiState.stops, origin)
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "Start Navigation",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    shape = RoundedCornerShape(16.dp)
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
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = pickerSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Set Starting Point",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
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
                            placeholder = {
                                Text(
                                    "Search start address or location…",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        )
                    },
                    expanded = startExpanded && (uiState.startSearchResults.isNotEmpty() || uiState.isStartSearching),
                    onExpandedChange = { startExpanded = it },
                    shape = RoundedCornerShape(20.dp),
                    colors = SearchBarDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isStartSearching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        LazyColumn {
                            items(uiState.startSearchResults, key = { "${it.lat},${it.lng}" }) { point ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = point.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                        )
                                    },
                                    colors = ListItemDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setOrigin(point)
                                        viewModel.setStartPickerOpen(false)
                                        viewModel.clearStartSearch()
                                    }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // TASK-022: "Use my current location" row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.requestCurrentLocationAsOrigin()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Use current location",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Use my current location",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}


