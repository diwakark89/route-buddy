package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.thewalkersoft.routebuddy.domain.model.Point

private fun toSequenceLetter(index: Int): String {
    val clamped = index.coerceIn(0, 25)
    return ('A'.code + clamped).toChar().toString()
}

/** Approximate height of a Material3 ListItem used for drag-threshold math. */
private val ITEM_HEIGHT_DP = 72.dp

/**
 * A single stop row in the bottom sheet stop list (#19 sub-task).
 *
 * Long-press anywhere on the row enters drag-reorder mode (TASK-031, TASK-032, TASK-034).
 *
 * @param onDragStart Called when long-press drag begins.
 * @param onDragEnd   Called when drag gesture ends or is cancelled.
 * @param onMove      Called with (from, to) index pair when a swap threshold is crossed.
 * @param isDragging  Whether this item is currently being dragged (applies elevation).
 */
@Composable
fun StopListItem(
    point: Point,
    index: Int,
    onDelete: (Point) -> Unit,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {},
    onMove: (from: Int, to: Int) -> Unit = { _, _ -> },
    isDragging: Boolean = false
) {
    val density = LocalDensity.current
    val itemHeightPx = with(density) { ITEM_HEIGHT_DP.toPx() }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInHorizontally(),
        exit = fadeOut() + slideOutHorizontally()
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = point.label.ifBlank { "Stop ${toSequenceLetter(index)}" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            supportingContent = {
                Text(
                    text = "%.4f, %.4f".format(point.lat, point.lng),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Drag handle (visual indicator)
                    Icon(
                        Icons.Default.DragHandle,
                        contentDescription = "Drag to reorder",
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Sequence badge
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = toSequenceLetter(index),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            trailingContent = {
                IconButton(onClick = { onDelete(point) }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete stop",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            },
            // TASK-032: long-press drag on entire row; TASK-034: elevation lift
            modifier = modifier
                .fillMaxWidth()
                .zIndex(if (isDragging) 1f else 0f)
                .shadow(
                    elevation = if (isDragging) 8.dp else 0.dp,
                    shape = MaterialTheme.shapes.small
                )
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { _ ->
                            accumulatedDrag = 0f
                            onDragStart()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumulatedDrag += dragAmount.y
                            val steps = (accumulatedDrag / itemHeightPx).toInt()
                            if (steps != 0) {
                                val targetIndex = (index + steps).coerceAtLeast(0)
                                onMove(index, targetIndex)
                                accumulatedDrag -= steps * itemHeightPx
                            }
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() }
                    )
                }
        )
    }
}
