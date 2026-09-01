package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.thewalkersoft.routebuddy.domain.model.Point
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point as GeoPoint

private const val ROUTE_LINE_SOURCE_ID = "route-line-source"
private const val ROUTE_LINE_LAYER_ID = "route-line-layer"

private const val STOP_SOURCE_START_ID = "stop-source-start"
private const val STOP_SOURCE_MIDDLE_ID = "stop-source-middle"
private const val STOP_SOURCE_DEST_ID = "stop-source-dest"

private const val STOP_BADGE_START_LAYER_ID = "stop-badge-start-layer"
private const val STOP_BADGE_MIDDLE_LAYER_ID = "stop-badge-middle-layer"
private const val STOP_BADGE_DEST_LAYER_ID = "stop-badge-destination-layer"

private const val STOP_LETTER_START_LAYER_ID = "stop-letter-start-layer"
private const val STOP_LETTER_MIDDLE_LAYER_ID = "stop-letter-middle-layer"
private const val STOP_LETTER_DEST_LAYER_ID = "stop-letter-dest-layer"

private const val POPUP_SOURCE_ID = "stop-popup-source"
private const val POPUP_LAYER_ID = "stop-popup-layer"

private const val PROP_SEQUENCE_LETTER = "sequenceLetter"
private const val PROP_POPUP_TEXT = "popupText"
/** Full address label shown in the tap popup (TASK-036). */
private const val PROP_ADDRESS_LABEL = "addressLabel"

private const val START_ACCENT_COLOR = "#00C853"
private const val MIDDLE_NEUTRAL_COLOR = "#2962FF"
private const val DESTINATION_ACCENT_COLOR = "#FF3D00"
private const val MISS_TAP_CLEAR_MS = 2000L

@Composable
fun MapSection(
    stops: List<Point>,
    modifier: Modifier = Modifier,
    recenterTrigger: Int = 0
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isPopupVisible by remember { mutableStateOf(false) }
    var popupAutoClearJob: Job? = remember { null }

    remember {
        MapLibre.getInstance(context, "", WellKnownTileServer.MapLibre)
    }

    val mapView = remember {
        MapView(context).apply {
            getMapAsync { map ->
                val styleUrl = "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json"
                map.setStyle(styleUrl) { style ->
                    updateMapContent(map, stops)
                }

                map.addOnMapClickListener { tapLatLng ->
                    val tappedFeature = queryTappedStopFeature(map, tapLatLng)
                    if (tappedFeature != null) {
                        // TASK-038: always cancel existing timer and start a fresh 2s one
                        popupAutoClearJob?.cancel()
                        showLetterPopup(map, tappedFeature)
                        isPopupVisible = true
                        popupAutoClearJob = coroutineScope.launch {
                            delay(MISS_TAP_CLEAR_MS)
                            hideLetterPopup(map)
                            isPopupVisible = false
                            popupAutoClearJob = null
                        }
                    } else if (isPopupVisible) {
                        // TASK-039: removed isPopupVisible && popupAutoClearJob == null guard
                        popupAutoClearJob?.cancel()
                        popupAutoClearJob = coroutineScope.launch {
                            delay(MISS_TAP_CLEAR_MS)
                            hideLetterPopup(map)
                            isPopupVisible = false
                            popupAutoClearJob = null
                        }
                    }
                    true
                }
            }
        }
    }

    LaunchedEffect(stops) {
        mapView.getMapAsync { map ->
            popupAutoClearJob?.cancel()
            popupAutoClearJob = null
            hideLetterPopup(map)
            isPopupVisible = false
            val currentStyle = map.style
            if (currentStyle == null || !currentStyle.isFullyLoaded) {
                val styleUrl = "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json"
                map.setStyle(styleUrl) {
                    updateMapContent(map, stops)
                }
            } else {
                updateMapContent(map, stops)
            }
        }
    }

    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0 && stops.isNotEmpty()) {
            mapView.getMapAsync { map ->
                if (stops.size == 1) {
                    map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(LatLng(stops[0].lat, stops[0].lng), 14.0)
                    )
                } else {
                    val boundsBuilder = LatLngBounds.Builder()
                    stops.forEach { boundsBuilder.include(LatLng(it.lat, it.lng)) }
                    map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100))
                }
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        onRelease = {
            popupAutoClearJob?.cancel()
            it.onDestroy()
        }
    )
}

private fun updateMapContent(map: MapLibreMap, stops: List<Point>) {
    val style = map.style ?: return

    style.removeLayer(ROUTE_LINE_LAYER_ID)
    style.removeSource(ROUTE_LINE_SOURCE_ID)

    val (startFeatures, middleFeatures, destFeatures) = buildStatusSeparatedFeatures(stops)
    upsertSource(style, STOP_SOURCE_START_ID, startFeatures)
    upsertSource(style, STOP_SOURCE_MIDDLE_ID, middleFeatures)
    upsertSource(style, STOP_SOURCE_DEST_ID, destFeatures)

    if (stops.size >= 2) {
        val lineCoords = stops.map { GeoPoint.fromLngLat(it.lng, it.lat) }
        val lineString = LineString.fromLngLats(lineCoords)
        upsertSource(
            style,
            ROUTE_LINE_SOURCE_ID,
            listOf(Feature.fromGeometry(lineString))
        )

        val lineLayer = LineLayer(ROUTE_LINE_LAYER_ID, ROUTE_LINE_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.lineColor("#2962FF"),
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        }
        style.addLayer(lineLayer)
    }

    ensureStopLayers(style)
    ensurePopupLayer(style)

    if (stops.isEmpty()) {
        hideLetterPopup(map)
        return
    }

    if (stops.size == 1) {
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(stops[0].lat, stops[0].lng), 14.0)
        )
    } else {
        val boundsBuilder = LatLngBounds.Builder()
        stops.forEach { boundsBuilder.include(LatLng(it.lat, it.lng)) }
        map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80))
    }
}

private fun upsertSource(
    style: org.maplibre.android.maps.Style,
    sourceId: String,
    features: List<Feature>
) {
    val featureCollection = FeatureCollection.fromFeatures(features)
    val source = style.getSourceAs<GeoJsonSource>(sourceId)
    if (source == null) {
        style.addSource(GeoJsonSource(sourceId, featureCollection))
    } else {
        source.setGeoJson(featureCollection)
    }
}

private fun ensureStopLayers(style: org.maplibre.android.maps.Style) {
    if (style.getLayer(STOP_BADGE_START_LAYER_ID) == null) {
        val startLayer = CircleLayer(STOP_BADGE_START_LAYER_ID, STOP_SOURCE_START_ID).apply {
            setProperties(
                PropertyFactory.circleColor(START_ACCENT_COLOR),
                PropertyFactory.circleRadius(18f),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor("#FFFFFF")
            )
        }
        if (style.getLayer(ROUTE_LINE_LAYER_ID) != null) {
            style.addLayerAbove(startLayer, ROUTE_LINE_LAYER_ID)
        } else {
            style.addLayer(startLayer)
        }
    }

    if (style.getLayer(STOP_BADGE_MIDDLE_LAYER_ID) == null) {
        val middleLayer = CircleLayer(STOP_BADGE_MIDDLE_LAYER_ID, STOP_SOURCE_MIDDLE_ID).apply {
            setProperties(
                PropertyFactory.circleColor(MIDDLE_NEUTRAL_COLOR),
                PropertyFactory.circleRadius(18f),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor("#FFFFFF")
            )
        }
        style.addLayerAbove(middleLayer, STOP_BADGE_START_LAYER_ID)
    }

    if (style.getLayer(STOP_BADGE_DEST_LAYER_ID) == null) {
        val destLayer = CircleLayer(STOP_BADGE_DEST_LAYER_ID, STOP_SOURCE_DEST_ID).apply {
            setProperties(
                PropertyFactory.circleColor(DESTINATION_ACCENT_COLOR),
                PropertyFactory.circleRadius(18f),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor("#FFFFFF")
            )
        }
        style.addLayerAbove(destLayer, STOP_BADGE_MIDDLE_LAYER_ID)
    }

    ensureLetterLayer(style, STOP_LETTER_START_LAYER_ID, STOP_SOURCE_START_ID, STOP_BADGE_DEST_LAYER_ID)
    ensureLetterLayer(style, STOP_LETTER_MIDDLE_LAYER_ID, STOP_SOURCE_MIDDLE_ID, STOP_LETTER_START_LAYER_ID)
    ensureLetterLayer(style, STOP_LETTER_DEST_LAYER_ID, STOP_SOURCE_DEST_ID, STOP_LETTER_MIDDLE_LAYER_ID)
}

private fun ensureLetterLayer(
    style: org.maplibre.android.maps.Style,
    layerId: String,
    sourceId: String,
    aboveLayerId: String
) {
    if (style.getLayer(layerId) != null) return

    val layer = SymbolLayer(layerId, sourceId).apply {
        setProperties(
            PropertyFactory.textField("{$PROP_SEQUENCE_LETTER}"),
            PropertyFactory.textColor("#FFFFFF"),
            PropertyFactory.textSize(18f),
            PropertyFactory.textHaloColor("#000000"),
            PropertyFactory.textHaloWidth(1.5f),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        )
    }
    style.addLayerAbove(layer, aboveLayerId)
}

private fun ensurePopupLayer(style: org.maplibre.android.maps.Style) {
    if (style.getSource(POPUP_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(POPUP_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }

    if (style.getLayer(POPUP_LAYER_ID) == null) {
        val popupLayer = SymbolLayer(POPUP_LAYER_ID, POPUP_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.textField("{$PROP_POPUP_TEXT}"),
                PropertyFactory.textColor("#FFFFFF"),
                PropertyFactory.textSize(15f),
                PropertyFactory.textHaloColor("#000000"),
                PropertyFactory.textHaloWidth(2f),
                PropertyFactory.textOffset(arrayOf(0f, -2.2f)),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true),
                PropertyFactory.visibility(Property.NONE)
            )
        }
        style.addLayerAbove(popupLayer, STOP_LETTER_DEST_LAYER_ID)
    }
}

private fun buildStatusSeparatedFeatures(stops: List<Point>): Triple<List<Feature>, List<Feature>, List<Feature>> {
    val startFeatures = mutableListOf<Feature>()
    val middleFeatures = mutableListOf<Feature>()
    val destFeatures = mutableListOf<Feature>()

    stops.forEachIndexed { index, stop ->
        val feature = Feature.fromGeometry(GeoPoint.fromLngLat(stop.lng, stop.lat)).apply {
            addStringProperty(PROP_SEQUENCE_LETTER, toSequenceLetter(index))
            // TASK-035: store full address for popup display
            addStringProperty(PROP_ADDRESS_LABEL, stop.label)
        }
        when {
            index == 0 -> startFeatures.add(feature)
            stops.size >= 2 && index == stops.size - 1 -> destFeatures.add(feature)
            else -> middleFeatures.add(feature)
        }
    }

    return Triple(startFeatures, middleFeatures, destFeatures)
}

private fun queryTappedStopFeature(map: MapLibreMap, tapLatLng: LatLng): Feature? {
    val point = map.projection.toScreenLocation(tapLatLng)
    return map.queryRenderedFeatures(
        point,
        STOP_LETTER_DEST_LAYER_ID,
        STOP_LETTER_MIDDLE_LAYER_ID,
        STOP_LETTER_START_LAYER_ID,
        STOP_BADGE_DEST_LAYER_ID,
        STOP_BADGE_MIDDLE_LAYER_ID,
        STOP_BADGE_START_LAYER_ID
    ).firstOrNull()
}

private fun showLetterPopup(map: MapLibreMap, feature: Feature) {
    val style = map.style ?: return
    val popupSource = style.getSourceAs<GeoJsonSource>(POPUP_SOURCE_ID) ?: return
    val geometry = feature.geometry() as? GeoPoint ?: return
    val letter = feature.getStringProperty(PROP_SEQUENCE_LETTER)
    // TASK-037: use full address label; fall back to letter if blank
    val addressLabel = feature.getStringProperty(PROP_ADDRESS_LABEL)?.takeIf { it.isNotBlank() } ?: letter

    val popupFeature = Feature.fromGeometry(GeoPoint.fromLngLat(geometry.longitude(), geometry.latitude())).apply {
        addStringProperty(PROP_POPUP_TEXT, addressLabel)
    }

    popupSource.setGeoJson(FeatureCollection.fromFeature(popupFeature))
    style.getLayerAs<SymbolLayer>(POPUP_LAYER_ID)?.setProperties(PropertyFactory.visibility(Property.VISIBLE))
}

private fun hideLetterPopup(map: MapLibreMap) {
    val style = map.style ?: return
    style.getSourceAs<GeoJsonSource>(POPUP_SOURCE_ID)?.setGeoJson(
        FeatureCollection.fromFeatures(emptyArray())
    )
    style.getLayerAs<SymbolLayer>(POPUP_LAYER_ID)?.setProperties(PropertyFactory.visibility(Property.NONE))
}

private fun toSequenceLetter(index: Int): String {
    val clamped = index.coerceIn(0, 25)
    return ('A'.code + clamped).toChar().toString()
}
