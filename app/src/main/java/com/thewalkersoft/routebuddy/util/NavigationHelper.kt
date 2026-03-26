package com.thewalkersoft.routebuddy.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.thewalkersoft.routebuddy.domain.model.Point

/**
 * Utility for launching Google Maps turn-by-turn navigation (#30, #31).
 *
 * Single Responsibility: intent construction and launch only.
 *
 * URI format: https://www.google.com/maps/dir/?api=1
 *   &destination=lat,lng
 *   &waypoints=lat1,lng1|lat2,lng2|...
 *   &travelmode=driving
 */
object NavigationHelper {

    /**
     * Launch navigation with the given ordered stops.
     *
     * - Last stop becomes the destination.
     * - All preceding stops become waypoints.
     * - Attempts Google Maps app first; falls back to browser (#31).
     *
     * @param context Android context for starting the intent.
     * @param stops   Ordered list of stops (minimum 2).
     */
    fun startNavigation(context: Context, stops: List<Point>) {
        if (stops.size < 2) return

        val destination = stops.last()
        val waypoints = stops.dropLast(1)

        val uriBuilder = StringBuilder("https://www.google.com/maps/dir/?api=1")
        uriBuilder.append("&destination=${destination.lat},${destination.lng}")

        if (waypoints.isNotEmpty()) {
            val waypointStr = waypoints.joinToString("|") { "${it.lat},${it.lng}" }
            uriBuilder.append("&waypoints=$waypointStr")
        }

        uriBuilder.append("&travelmode=driving")

        val uri = Uri.parse(uriBuilder.toString())

        // Attempt Google Maps app
        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }

        if (mapsIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapsIntent)
        } else {
            // Fallback: open in default browser (#31)
            val browserIntent = Intent(Intent.ACTION_VIEW, uri)
            context.startActivity(browserIntent)
            Toast.makeText(
                context,
                "Opening in browser (Maps app not found)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

