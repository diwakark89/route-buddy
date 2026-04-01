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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thewalkersoft.routebuddy.ui.UiCopy

/**
 * Collapsed bottom-sheet content showing route summary, Optimize button,
 * and a compact Set Start trigger (#21, TASK-018, TASK-019).
 *
 * @param totalDistanceKm      Total route distance in km.
 * @param estimatedTimeMinutes Estimated driving time in minutes.
 * @param stopCount            Current number of stops.
 * @param isOptimizing         Whether optimization is in progress.
 * @param onOptimize           Called when user taps Optimize.
 * @param onSetStart           Called when user taps Set Start (TASK-018).
 * @param originLabel          If non-null, shown as "From: <label>" (TASK-019).
 */
@Composable
fun RouteSummary(
    totalDistanceKm: Double,
    estimatedTimeMinutes: Int,
    stopCount: Int,
    isOptimizing: Boolean,
    onOptimize: () -> Unit,
    onSetStart: () -> Unit = {},
    originLabel: String? = null,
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
            // Left: stop count + distance + origin subtitle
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
                // TASK-019: show origin label when set
                if (originLabel != null) {
                    Text(
                        text = "From: $originLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Right: Optimize + Set Start buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // TASK-018: compact Set Start button
                FilledTonalButton(
                    onClick = onSetStart,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = UiCopy.SET_START_LABEL
                    }
                ) {
                    Text(UiCopy.SET_START_LABEL)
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
