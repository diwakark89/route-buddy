package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Collapsed bottom-sheet content showing route summary and Optimize button (#21).
 *
 * @param totalDistanceKm     Total route distance in km.
 * @param estimatedTimeMinutes Estimated driving time in minutes.
 * @param stopCount           Current number of stops.
 * @param isOptimizing        Whether optimization is in progress.
 * @param onOptimize          Called when user taps Optimize.
 */
@Composable
fun RouteSummary(
    totalDistanceKm: Double,
    estimatedTimeMinutes: Int,
    stopCount: Int,
    isOptimizing: Boolean,
    onOptimize: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Summary row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "$stopCount stop${if (stopCount != 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "%.1f km • ~%d min".format(totalDistanceKm, estimatedTimeMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = onOptimize,
                enabled = stopCount >= 2 && !isOptimizing,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text(if (isOptimizing) "Optimizing…" else "Optimize")
            }
        }

        if (isOptimizing) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        }
    }
}

