package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.thewalkersoft.routebuddy.domain.model.Point
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.plugins.annotation.SymbolManager
import org.maplibre.android.plugins.annotation.SymbolOptions
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString

/**
 * MapLibre GL map composable (#18).
 *
 * Re-renders markers and polyline when [stops] change.
 * Auto-zooms to fit all markers.
 *
 * Note: Requires a valid style URL. Using the free MapLibre demo tiles for now.
 * Replace STYLE_URL with a MapTiler or self-hosted vector tile endpoint for production.
 */
@Composable
fun MapSection(
    stops: List<Point>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Initialize MapLibre once
    DisposableEffect(Unit) {
        MapLibre.getInstance(context)
        onDispose { }
    }

    val mapView = remember {
        MapView(context).apply {
            getMapAsync { map ->
                map.setStyle("https://demotiles.maplibre.org/style.json")
            }
        }
    }

    // Update markers + polyline whenever stops change
    LaunchedEffect(stops) {
        mapView.getMapAsync { map ->
            updateMapContent(map, stops)
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        onRelease = { it.onDestroy() }
    )
}

/**
 * Clears previous annotations and redraws markers + polyline for current stops.
 */
private fun updateMapContent(map: MapLibreMap, stops: List<Point>) {
    val style = map.style ?: return

    // ── Remove previous route line ────────────────────────────────────
    style.removeLayer("route-line-layer")
    style.removeSource("route-line-source")

    // ── Remove previous markers ───────────────────────────────────────
    // MapLibre annotations API: clear all
    map.markers.forEach { map.removeMarker(it) }

    if (stops.isEmpty()) return

    // ── Add markers ───────────────────────────────────────────────────
    stops.forEachIndexed { index, point ->
        val markerOptions = org.maplibre.android.annotations.MarkerOptions()
            .position(LatLng(point.lat, point.lng))
            .title("${index + 1}. ${point.label}")
        map.addMarker(markerOptions)
    }

    // ── Draw polyline ─────────────────────────────────────────────────
    if (stops.size >= 2) {
        val lineCoords = stops.map { org.maplibre.geojson.Point.fromLngLat(it.lng, it.lat) }
        val lineString = LineString.fromLngLats(lineCoords)
        val geoJsonSource = GeoJsonSource(
            "route-line-source",
            FeatureCollection.fromFeature(Feature.fromGeometry(lineString))
        )
        style.addSource(geoJsonSource)

        val lineLayer = LineLayer("route-line-layer", "route-line-source").apply {
            setProperties(
                PropertyFactory.lineColor("#FF6200EE"),
                PropertyFactory.lineWidth(4f)
            )
        }
        style.addLayer(lineLayer)
    }

    // ── Auto-zoom to fit all markers ──────────────────────────────────
    if (stops.size == 1) {
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                LatLng(stops[0].lat, stops[0].lng), 14.0
            )
        )
    } else {
        val boundsBuilder = LatLngBounds.Builder()
        stops.forEach { boundsBuilder.include(LatLng(it.lat, it.lng)) }
        map.animateCamera(
            CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80)
        )
    }
}

