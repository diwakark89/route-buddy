package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Contextual tooltip that adapts its message based on current stop count (#24).
 *
 * State A (0 stops): "Type an address to begin your route."
 * State B (2-9 stops): "Drag to reorder, or tap 'Optimize'."
 * State C (10 stops): Suppressed — Snackbar shown instead (#25).
 */
@Composable
fun ContextualTooltip(
    stopCount: Int,
    modifier: Modifier = Modifier
) {
    val message = when {
        stopCount == 0 -> "Type an address to begin your route."
        stopCount == 1 -> "Add one more stop to enable optimization."
        stopCount in 2..9 -> "Drag to reorder, or tap 'Optimize'."
        else -> null // 10 stops — tooltip suppressed
    }

    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        message?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

