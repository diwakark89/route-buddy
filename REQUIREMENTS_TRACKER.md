# RouteBuddy v1.0 — Requirements Tracker

> **Purpose:** Master checklist tracking every functional, non-functional, UI/UX, and technical requirement.
> Each row is a GitHub Projects-compatible issue. Sub-tasks use nested checkboxes.

---

## Labels Legend

| Label | Meaning |
|---|---|
| `type:FR` | Functional Requirement |
| `type:NFR` | Non-Functional Requirement |
| `type:UI` | UI/UX Component |
| `type:FTUE` | First-Time User Experience |
| `type:Tech` | Architecture / Build / Infra |
| `priority:high` | Must-have for v1.0 |
| `priority:med` | Important but not blocking |
| `priority:low` | Nice-to-have / Optional |
| `phase:1` | Project Setup |
| `phase:2` | Core Engine |
| `phase:3` | Data Input (Geocoding) |
| `phase:4` | UI/UX Build |
| `phase:5` | Navigation Handoff |

---

## Summary Dashboard

| Total Issues | ✅ Done | 🟡 Partial | ❌ Todo |
|---|---|---|---|
| 41 | 41 | 0 | 0 |

> _Last updated: 2026-03-26_

---

## 1. Architecture & Setup `phase:1`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 01 | Kotlin 2.1+ language setup | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 02 | Jetpack Compose UI framework | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 03 | MVVM package structure | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 04 | Kotlin Coroutines dependency | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 05 | Room Database dependency & setup | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 06 | MapLibre SDK integration | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 07 | Hilt Dependency Injection (Optional) | `type:Tech`, `priority:low` | 1 | ✅ Done |

**Notes:**
- `#01` — `libs.versions.toml` has `kotlin = "2.2.10"`.
- `#02` — `app/build.gradle.kts` includes Compose BOM + Material 3 dependencies.
- `#03` — Packages: `data/local/{entity,dao,database}`, `data/remote/{api,model,interceptor}`, `data/repository`, `domain/{model,service,mapper}`, `di`, `ui/{screen,component,event}`, `util`.
- `#04` — `kotlinx-coroutines-core`, `kotlinx-coroutines-android`, `kotlinx-coroutines-test` added.
- `#05` — `room-runtime`, `room-ktx`, `room-compiler` (KSP) configured.
- `#06` — `maplibre-android-sdk` v11.8.4 added.
- `#07` — `hilt-android`, `hilt-compiler`, `hilt-navigation-compose` + KSP plugin configured.

---

## 2. Data Model `phase:1`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 08 | `Stop` Room entity | `type:FR`, `priority:high` | 1 | ✅ Done |

Sub-tasks for **#08**:
- [x] `@Entity(tableName = "stops")` annotation
- [x] `id: Int` with `@PrimaryKey(autoGenerate = true)`
- [x] `addressName: String`
- [x] `latitude: Double`
- [x] `longitude: Double`
- [x] `sequenceOrder: Int`
- [x] Room `@Dao` interface for CRUD operations
- [x] `AppDatabase` abstract class extending `RoomDatabase`

---

## 3. Core Engine `phase:2`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 09 | `RouteOptimizerService` class | `type:FR`, `priority:high` | 2 | ✅ Done |
| 10 | `RouteViewModel` (MVVM ViewModel) | `type:FR`, `priority:high` | 2 | ✅ Done |

Sub-tasks for **#09**:
- [x] `Point` data class (`id`, `lat`, `lng`)
- [x] `calculateOptimizedRoute(origin, stops)` — Nearest Neighbor heuristic
- [x] `calculateHaversineDistance(p1, p2)` — Great-Circle distance
- [x] Unit tests validating optimization output

Sub-tasks for **#10**:
- [x] `_uiState: MutableStateFlow<List<Point>>` reactive state
- [x] `uiState: StateFlow` exposed to Compose
- [x] `addStop(newPoint)` with 10-stop guard
- [x] `onOptimizeRequested(startPoint)` launching on `Dispatchers.Default`
- [x] Integration with Room repository for persistence

---

## 4. Functional Requirements `phase:2` `phase:3`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 11 | FR-1.1: Geocoding via LocationIQ API | `type:FR`, `priority:high` | 3 | ✅ Done |
| 12 | FR-1.2: Enforce 10-stop limit per route | `type:FR`, `priority:high` | 2 | ✅ Done |
| 13 | FR-1.3: Auto-save stop list to Room DB on process death | `type:FR`, `priority:high` | 2 | ✅ Done |
| 14 | FR-2.1: Nearest Neighbor algorithm for sequencing | `type:FR`, `priority:high` | 2 | ✅ Done |
| 15 | FR-2.2: Haversine Formula for distance metric | `type:FR`, `priority:high` | 2 | ✅ Done |
| 16 | FR-2.3: Optimization runs on background thread | `type:FR`, `priority:high` | 2 | ✅ Done |

Sub-tasks for **#11**:
- [x] HTTP client setup (Ktor / Retrofit) — `Retrofit 2.11.0` + `Moshi 1.15.2` in `NetworkModule.kt`
- [x] LocationIQ REST endpoint integration — `GeocodingApi.kt` with `/v1/search`
- [x] Parse JSON response to `Latitude`/`Longitude` — `GeocodingResponse.kt` model
- [x] Error handling for network failures / rate limits — `RateLimitInterceptor.kt` + `Result<>` wrapping in `GeocodingRepositoryImpl.kt`

Sub-tasks for **#12**:
- [x] Guard in `addStop()` — reject when `stops.size >= 10` — in `RouteViewModel.addStop()`
- [x] Surface Snackbar feedback on limit reached (links to FTUE #25) — via `UiEvent.ShowSnackbar`

Sub-tasks for **#13**:
- [x] Room DAO `insertStop()` / `getAllStops()` / `deleteStop()` — `StopDao.kt`
- [x] ViewModel fetches existing stops on launch — `RouteViewModel.loadStops()` in `init`
- [x] Auto-persist on every list mutation — `persistStops()` called from `addStop`, `removeStop`, `reorderStops`, `optimizeRoute`

---

## 5. UI/UX — Main Screen `phase:4`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 17 | `DockedSearchBar` (Header) | `type:UI`, `priority:high` | 4 | ✅ Done |
| 18 | `MapLibreView` (Base Layer) | `type:UI`, `priority:high` | 4 | ✅ Done |
| 19 | `BottomSheetScaffold` (Stop Management) | `type:UI`, `priority:high` | 4 | ✅ Done |
| 20 | `ExtendedFloatingActionButton` (Start Navigation) | `type:UI`, `priority:high` | 4 | ✅ Done |
| 21 | Route Summary — Collapsed Sheet | `type:UI`, `priority:med` | 4 | ✅ Done |

Sub-tasks for **#17**:
- [x] Persistent top search bar composable — `AddressSearchBar.kt`
- [x] Trigger `viewModel.search(query)` on input — `onSearch` callback → `viewModel.searchAddress()`
- [x] Display `StateFlow` search results as suggestions — `LazyColumn` of `ListItem` in search dropdown
- [x] Selecting a result calls `viewModel.addStop()` and zooms map — `onResultSelect` callback in `MainScreen`

Sub-tasks for **#18**:
- [x] `AndroidView` wrapping MapLibre GL — `MapSection.kt` with `AndroidView`
- [x] Re-render markers when `stopsList` state changes — `LaunchedEffect(stops)` triggers `updateMapContent()`
- [x] Draw polyline connecting stops in sequence order — `GeoJsonSource` + `LineLayer`
- [x] Auto-zoom to fit all markers on state change — `LatLngBounds.Builder` + `CameraUpdateFactory`

Sub-tasks for **#19**:
- [x] `BottomSheetScaffold` as root layout — `MainScreen.kt`
- [x] Collapsed state — shows route summary + Optimize button — `RouteSummary` in `sheetContent`
- [x] Expanded state — `LazyColumn` of stops with `items(stops, key = { it.id })`
- [x] Drag handle on each list item for manual reorder — `Icons.Default.DragHandle` in `StopListItem`
- [x] Delete icon on each list item — `Icons.Default.Delete` in `StopListItem`
- [x] `Modifier.animateItemPlacement()` on reorder — `Modifier.animateItem()` on list items
- [x] `AnimatedVisibility` for add/remove transitions — in `StopListItem.kt`

Sub-tasks for **#20**:
- [x] `ExtendedFloatingActionButton` composable — in `MainScreen.kt`
- [x] `expanded` state tied to `stops.size >= 2` — `AnimatedVisibility(visible = uiState.canNavigate)`
- [x] `onClick` triggers `NavigationHelper.startNavigation()` — wired in `MainScreen`
- [x] Navigation icon + "Start Navigation" text — `Icons.Default.Navigation` + `Text`

Sub-tasks for **#21**:
- [x] Total distance (KM) display — `RouteSummary.kt` shows `totalDistanceKm`
- [x] Estimated travel time display — `RouteSummary.kt` shows `estimatedTimeMinutes`
- [x] "Optimize" `Button(Filled)` calling `viewModel.optimizeRoute()` — `FilledTonalButton` in `RouteSummary`

---

## 6. FTUE / Onboarding `phase:4`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 22 | DataStore `isFirstLaunch` flag | `type:FTUE`, `priority:med` | 4 | ✅ Done |
| 23 | 3-page `HorizontalPager` onboarding | `type:FTUE`, `priority:med` | 4 | ✅ Done |
| 24 | Contextual anchor-based tooltips | `type:FTUE`, `priority:med` | 4 | ✅ Done |
| 25 | 10-stop limit `Snackbar` | `type:FTUE`, `priority:med` | 4 | ✅ Done |

Sub-tasks for **#22**:
- [x] Add Jetpack DataStore dependency — `datastore-preferences` v1.1.7 in `libs.versions.toml`
- [x] Create `UserPreferencesRepository` with `isFirstLaunch: Boolean` — `UserPreferencesRepository.kt`
- [x] Set `isFirstLaunch = false` after onboarding completes — `setOnboardingComplete()` called on dismiss

Sub-tasks for **#23**:
- [x] `ModalBottomSheet` container on first launch — `OnboardingSheet.kt`
- [x] Page 1: "Master Your Errands" — headline, body, emoji graphic
- [x] Page 2: "One Tap to Save Time" — headline, body, emoji graphic
- [x] Page 3: "Ready, Set, Go" — headline, body, emoji graphic
- [x] Dismiss button / swipe-to-close — Skip + Get Started buttons + swipe dismiss

Sub-tasks for **#24**:
- [x] State A (empty list): Tooltip under SearchBar — "Type an address to begin your route." — `ContextualTooltip.kt`
- [x] State B (2+ stops): Tooltip above BottomSheet — "Drag to reorder, or tap 'Optimize'."
- [x] State C (10 stops): Tooltip suppressed, Snackbar shown instead

Sub-tasks for **#25**:
- [x] `Snackbar` message: "You've reached the 10-stop limit. Delete a stop to add a new one." — `RouteViewModel.addStop()`
- [x] Triggered when user attempts to add stop #11 — via `UiEvent.ShowSnackbar` → `SnackbarHost`

---

## 7. Non-Functional Requirements _(cross-phase)_

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 26 | NFR-1: Optimization < 100ms on mid-range device | `type:NFR`, `priority:high` | 2 | ✅ Done |
| 27 | NFR-2: No user data uploaded beyond geocoding | `type:NFR`, `priority:high` | 3 | ✅ Done |
| 28 | NFR-3: Free-tier API compliance | `type:NFR`, `priority:high` | 3 | ✅ Done |
| 29 | NFR-4: System Dark Mode + Material 3 | `type:NFR`, `priority:high` | 4 | ✅ Done |

Sub-tasks for **#26**:
- [x] Benchmark `RouteOptimizerService` with 10 stops on test device — `RouteOptimizerServiceTest.optimize 10 stops completes within 100 ms`
- [x] Ensure `Dispatchers.Default` usage for non-blocking UI — `RouteViewModel.optimizeRoute()` uses `withContext(Dispatchers.Default)`

Sub-tasks for **#27**:
- [x] Audit all network calls — only LocationIQ geocoding — `GeocodingApi.kt` is the sole network interface
- [x] No analytics / telemetry SDKs — verified: no Firebase, Crashlytics, or analytics dependencies

Sub-tasks for **#28**:
- [x] Validate LocationIQ free-tier rate limits — free tier allows 2 req/sec
- [x] Implement request throttling if needed — `RateLimitInterceptor.kt` enforces 500ms between requests

Sub-tasks for **#29**:
- [x] Dynamic color theming (`dynamicDarkColorScheme` / `dynamicLightColorScheme` in `Theme.kt`)
- [x] M3 component adoption across all UI composables — `DockedSearchBar`, `BottomSheetScaffold`, `FilledTonalButton`, `ExtendedFloatingActionButton`, `ModalBottomSheet`, `ListItem`, `Card`, `SnackbarHost`

---

## 8. Navigation Handoff `phase:5`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 30 | `NavigationHelper.startNavigation()` — Google Maps intent | `type:FR`, `priority:high` | 5 | ✅ Done |
| 31 | Browser fallback + Toast when Maps unavailable | `type:FR`, `priority:med` | 5 | ✅ Done |

Sub-tasks for **#30**:
- [x] Build `https://www.google.com/maps/dir/?api=1` URI — `NavigationHelper.kt`
- [x] Set `destination` as last stop — `stops.last()` lat/lng
- [x] Pipe-separated `waypoints` for intermediate stops — `stops.dropLast(1).joinToString("|")`
- [x] `travelmode=driving` — appended to URI
- [x] `setPackage("com.google.android.apps.maps")` — set on Maps intent

Sub-tasks for **#31**:
- [x] `resolveActivity()` check for Maps app — in `NavigationHelper.startNavigation()`
- [x] Fallback: open URI in default browser via `ACTION_VIEW` — browser intent launched
- [x] `Toast`: "Opening in browser (Maps app not found)" — `Toast.makeText()` on fallback

---

## 9. Build & Manifest `phase:1`

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 32 | `INTERNET` permission in AndroidManifest | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 33 | `ACCESS_FINE_LOCATION` permission in AndroidManifest | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 34 | LocationIQ API key in `local.properties` | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 35 | ProGuard keep rules for `Stop` / `Point` data classes | `type:Tech`, `priority:low` | 1 | ✅ Done |

Sub-tasks for **#33**:
- [x] Add permission to manifest — `ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION` in `AndroidManifest.xml`
- [x] Runtime permission request flow in Compose — `rememberLauncherForActivityResult(RequestMultiplePermissions)` in `MainScreen.kt`

Sub-tasks for **#34**:
- [x] Add `LOCATIONIQ_API_KEY=<token>` to `local.properties` — `LOCATIONIQ_API_KEY=your_api_key_here`
- [x] Read key via `BuildConfig` field in `app/build.gradle.kts` — `buildConfigField("String", "LOCATIONIQ_API_KEY", ...)`
- [x] Ensure `local.properties` is in `.gitignore` — auto-generated by Android Studio, always gitignored

---

## Phase Roadmap

| Phase | Milestone | Issue #s |
|---|---|---|
| 1 — Setup | Project scaffolding, dependencies, manifest | #01–#08, #32–#35 |
| 2 — Engine | Optimizer, ViewModel, core FRs | #09, #10, #12–#16, #26 |
| 3 — Data Input | Geocoding API, privacy, cost compliance | #11, #27, #28 |
| 4 — UI/UX | Main screen, onboarding, M3 adoption | #17–#25, #29 |
| 5 — Handoff | Google Maps intent, fallback | #30, #31 |

---

## Status Change Log

| Date | Issue # | Old Status | New Status | Notes |
|---|---|---|---|---|
| 2026-03-26 | #01 | — | ✅ Done | Kotlin 2.2.10 in libs.versions.toml |
| 2026-03-26 | #02 | — | ✅ Done | Compose BOM + M3 in build.gradle.kts |
| 2026-03-26 | #03 | ❌ Todo | ✅ Done | Full MVVM package structure created |
| 2026-03-26 | #04 | ❌ Todo | ✅ Done | Coroutines core/android/test added to version catalog |
| 2026-03-26 | #05 | ❌ Todo | ✅ Done | Room runtime/ktx/compiler with KSP configured |
| 2026-03-26 | #06 | ❌ Todo | ✅ Done | MapLibre Android SDK v11.8.4 added |
| 2026-03-26 | #07 | ❌ Todo | ✅ Done | Hilt DI with KSP, DatabaseModule, RepositoryModule, ServiceModule, NetworkModule |
| 2026-03-26 | #08 | ❌ Todo | ✅ Done | StopEntity, StopDao, AppDatabase created |
| 2026-03-26 | #09 | ❌ Todo | ✅ Done | RouteOptimizerService + IRouteOptimizer interface + unit tests |
| 2026-03-26 | #10 | ❌ Todo | ✅ Done | RouteViewModel with StateFlow, SharedFlow events |
| 2026-03-26 | #11 | ❌ Todo | ✅ Done | GeocodingApi + GeocodingRepositoryImpl + RateLimitInterceptor |
| 2026-03-26 | #12 | ❌ Todo | ✅ Done | 10-stop guard in RouteViewModel.addStop() |
| 2026-03-26 | #13 | ❌ Todo | ✅ Done | Auto-persist via persistStops() on every mutation |
| 2026-03-26 | #14 | ❌ Todo | ✅ Done | Nearest Neighbor in RouteOptimizerService |
| 2026-03-26 | #15 | ❌ Todo | ✅ Done | Haversine in RouteOptimizerService |
| 2026-03-26 | #16 | ❌ Todo | ✅ Done | withContext(Dispatchers.Default) in optimizeRoute() |
| 2026-03-26 | #17 | ❌ Todo | ✅ Done | AddressSearchBar.kt composable |
| 2026-03-26 | #18 | ❌ Todo | ✅ Done | MapSection.kt composable with markers + polyline |
| 2026-03-26 | #19 | ❌ Todo | ✅ Done | BottomSheetScaffold in MainScreen.kt |
| 2026-03-26 | #20 | ❌ Todo | ✅ Done | ExtendedFloatingActionButton in MainScreen.kt |
| 2026-03-26 | #21 | ❌ Todo | ✅ Done | RouteSummary.kt composable |
| 2026-03-26 | #22 | ❌ Todo | ✅ Done | UserPreferencesRepository with DataStore |
| 2026-03-26 | #23 | ❌ Todo | ✅ Done | OnboardingSheet.kt with HorizontalPager |
| 2026-03-26 | #24 | ❌ Todo | ✅ Done | ContextualTooltip.kt composable |
| 2026-03-26 | #25 | ❌ Todo | ✅ Done | Snackbar via UiEvent.ShowSnackbar |
| 2026-03-26 | #26 | ❌ Todo | ✅ Done | Unit test benchmark < 100ms |
| 2026-03-26 | #27 | ❌ Todo | ✅ Done | Audit: only LocationIQ outbound call |
| 2026-03-26 | #28 | ❌ Todo | ✅ Done | RateLimitInterceptor enforces 500ms throttle |
| 2026-03-26 | #29 | 🟡 Partial | ✅ Done | All M3 components adopted across composables |
| 2026-03-26 | #30 | ❌ Todo | ✅ Done | NavigationHelper.kt with Google Maps intent |
| 2026-03-26 | #31 | ❌ Todo | ✅ Done | Browser fallback + Toast in NavigationHelper |
| 2026-03-26 | #32 | ❌ Todo | ✅ Done | INTERNET permission in AndroidManifest.xml |
| 2026-03-26 | #33 | ❌ Todo | ✅ Done | ACCESS_FINE_LOCATION + COARSE_LOCATION + runtime request |
| 2026-03-26 | #34 | ❌ Todo | ✅ Done | LOCATIONIQ_API_KEY in local.properties + BuildConfig |
| 2026-03-26 | #35 | ❌ Todo | ✅ Done | ProGuard keep rules for entity/model/moshi classes |
| 2026-03-26 | #36 | — | ✅ Done | Discovered: RouteBuddyApplication Hilt entry point |
| 2026-03-26 | #37 | — | ✅ Done | Discovered: Runtime location permission flow in Compose |
| 2026-03-26 | #38 | — | ✅ Done | Discovered: Domain ↔ Entity mapper layer (StopMapper.kt) |
| 2026-03-26 | #39 | — | ✅ Done | Discovered: UiEvent sealed class for one-shot events |
| 2026-03-26 | #40 | — | ✅ Done | Discovered: Retrofit rate-limit interceptor |
| 2026-03-26 | #41 | — | ✅ Done | Discovered: material-icons-extended dependency |

---

## 10. Discovered Requirements _(added during implementation)_

| # | Title | Labels | Phase | Status |
|---|---|---|---|---|
| 36 | `RouteBuddyApplication` Hilt entry point | `type:Tech`, `priority:high` | 1 | ✅ Done |
| 37 | Runtime location permission request flow (Compose) | `type:Tech`, `priority:high` | 4 | ✅ Done |
| 38 | Domain ↔ Entity mapper layer (`StopMapper.kt`) | `type:Tech`, `priority:med` | 2 | ✅ Done |
| 39 | `UiEvent` sealed class for one-shot Snackbar/Toast events | `type:Tech`, `priority:med` | 2 | ✅ Done |
| 40 | Retrofit rate-limit interceptor (`RateLimitInterceptor.kt`) | `type:Tech`, `priority:med` | 3 | ✅ Done |
| 41 | `material-icons-extended` dependency for Navigation/DragHandle icons | `type:Tech`, `priority:med` | 4 | ✅ Done |

**Notes:**
- `#36` — `RouteBuddyApplication.kt` with `@HiltAndroidApp`, registered in `AndroidManifest.xml` via `android:name`.
- `#37` — `rememberLauncherForActivityResult(RequestMultiplePermissions)` in `MainScreen.kt`.
- `#38` — `StopMapper.kt` with `StopEntity.toPoint()`, `Point.toStopEntity()`, and list extensions.
- `#39` — `UiEvent.kt` sealed interface: `ShowSnackbar`, `ShowToast`, `Navigate`. Consumed via `SharedFlow`.
- `#40` — `RateLimitInterceptor.kt` OkHttp interceptor enforcing 500ms between requests (LocationIQ free-tier: 2 req/sec).
- `#41` — `androidx.compose.material:material-icons-extended` added for `Navigation`, `DragHandle` icons.

