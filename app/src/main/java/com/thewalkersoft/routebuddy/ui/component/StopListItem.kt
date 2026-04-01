package com.thewalkersoft.routebuddy.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.thewalkersoft.routebuddy.domain.model.Point

/**
 * A single stop row in the bottom sheet stop list.
 *
 * Drag-to-reorder is handled externally via sh.calvin.reorderable:
 * the caller wraps this composable in ReorderableItem and passes
 * Modifier.longPressDraggableHandle() as the [modifier].
 *
 * @param displayIndex 1-based position number shown in the badge (1–10).
 * @param isDragging   Whether this item is currently being dragged — applies
 *                     graphicsLayer scale lift + increased shadow.
 */
@Composable
fun StopListItem(
    point: Point,
    displayIndex: Int,
    onDelete: (Point) -> Unit,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInHorizontally(),
        exit = fadeOut() + slideOutHorizontally()
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = point.label.ifBlank { "Stop $displayIndex" },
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
                    // Drag handle — visual indicator; Modifier.longPressDraggableHandle()
                    // is applied via the outer modifier by the ReorderableItem caller.
                    Icon(
                        Icons.Default.DragHandle,
                        contentDescription = "Drag to reorder",
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Numeric sequence badge (1–10)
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
                                text = displayIndex.toString(),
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
            modifier = modifier
                .fillMaxWidth()
                .zIndex(if (isDragging) 1f else 0f)
                .shadow(
                    elevation = if (isDragging) 12.dp else 0.dp,
                    shape = MaterialTheme.shapes.small
                )
                .graphicsLayer {
                    val scale = if (isDragging) 1.03f else 1f
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}
