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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thewalkersoft.routebuddy.ui.UiCopy

/**
 * Collapsed bottom-sheet content showing route summary, Optimize button,
 * and a compact Set Start trigger (#21, TASK-018, TASK-019, TASK-053).
 *
 * Two-row layout (REQ-003):
 *   Row 1 — stop count · distance · time · optional origin label (stats only)
 *   Row 2 — Set Start and Optimize buttons, each weight(1f) so text never wraps
 */
@Composable
fun RouteSummary(
    totalDistanceKm: Double,
    estimatedTimeMinutes: Int,
    stopCount: Int,
    isOptimizing: Boolean,
    onOptimize: () -> Unit,
    modifier: Modifier = Modifier,
    onSetStart: () -> Unit = {},
    originLabel: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // ── Row 1: stats ──────────────────────────────────────────────
        Column(modifier = Modifier.fillMaxWidth()) {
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

        Spacer(modifier = Modifier.height(10.dp))

        // ── Row 2: action buttons (equal width, never wrap) ───────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // TASK-018: compact Set Start button
            FilledTonalButton(
                onClick = onSetStart,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = UiCopy.SET_START_LABEL }
            ) {
                Text(UiCopy.SET_START_LABEL)
            }

            FilledTonalButton(
                onClick = onOptimize,
                enabled = stopCount >= 2 && !isOptimizing,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.weight(1f)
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
