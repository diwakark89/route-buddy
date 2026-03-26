package com.thewalkersoft.routebuddy.ui.screen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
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
import com.thewalkersoft.routebuddy.ui.component.StopListItem
import com.thewalkersoft.routebuddy.ui.event.UiEvent
import com.thewalkersoft.routebuddy.util.NavigationHelper
import kotlinx.coroutines.launch

/**
 * Main screen composable integrating all UI components (#17–#21, #24, #25, #29).
 *
 * Layout hierarchy:
 *   BottomSheetScaffold
 *   ├── sheetContent: RouteSummary (collapsed) + LazyColumn of stops (expanded)
 *   └── content: MapSection + AddressSearchBar overlay + FAB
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

    // ── One-shot UI events → Snackbar (#25) ─────────────────────────
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.ShowToast -> {
                    android.widget.Toast.makeText(context, event.message, android.widget.Toast.LENGTH_SHORT).show()
                }
                is UiEvent.Navigate -> { /* handled by NavHost if added */ }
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
            // Collapsed: Route summary + Optimize button (#21)
            RouteSummary(
                totalDistanceKm = uiState.totalDistanceKm,
                estimatedTimeMinutes = uiState.estimatedTimeMinutes,
                stopCount = uiState.stops.size,
                isOptimizing = uiState.isOptimizing,
                onOptimize = { viewModel.optimizeRoute() }
            )

            // Expanded: stop list (#19 sub-tasks)
            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = uiState.stops,
                    key = { _, point -> point.id }
                ) { index, point ->
                    StopListItem(
                        point = point,
                        index = index,
                        onDelete = { viewModel.removeStop(it) },
                        modifier = Modifier.animateItem()
                    )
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

            // ── Start Navigation FAB (#20) ──────────────────────────
            AnimatedVisibility(
                visible = uiState.canNavigate,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = { NavigationHelper.startNavigation(context, uiState.stops) },
                    icon = { Icon(Icons.Default.Navigation, contentDescription = null) },
                    text = { Text("Start Navigation") },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            }
        }
    }
}

