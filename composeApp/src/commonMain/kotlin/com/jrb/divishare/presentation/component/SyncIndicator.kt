package com.jrb.divishare.presentation.component

import divishare.composeapp.generated.resources.illustration_call_service
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.SyncStatus
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.sync_discard
import divishare.composeapp.generated.resources.sync_failed
import divishare.composeapp.generated.resources.sync_failed_title
import divishare.composeapp.generated.resources.sync_pending_desc
import divishare.composeapp.generated.resources.sync_failed_desc
import divishare.composeapp.generated.resources.sync_retry
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val IndicatorIconSize = 20.dp

/**
 * A small floating mark that shows when changes made on this device are not on the server yet. Tapping it explains
 * why: the changes wait for a connection, or the server refused some and the person decides what to do with them.
 */
@Composable
fun SyncStatusIndicator(
    status: SyncStatus,
    onPendingClick: () -> Unit,
    onFailedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status.pending == 0 && status.failed == 0) return
    val refused = status.failed > 0
    val count = if (refused) status.failed else status.pending

    Surface(
        onClick = if (refused) onFailedClick else onPendingClick,
        modifier = modifier,
        shape = CircleShape,
        // A change the server refused needs a decision but nothing is broken, so it is a warning and not an error
        color = if (refused) DiviShareTheme.colors.warningContainer else DiviShareTheme.colors.infoContainer,
        contentColor = if (refused) DiviShareTheme.colors.onWarningContainer else DiviShareTheme.colors.onInfoContainer,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)
        ) {
            Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = stringResource(if (refused) Res.string.sync_failed_desc else Res.string.sync_pending_desc),
                modifier = Modifier.size(IndicatorIconSize)
            )
            Text(text = count.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * The indicator, which can be dragged anywhere over the screen: on release it sticks to the nearest of the four
 * edges, never staying in the middle, and the bottom edge is the top of the floating bar.
 */
@Composable
fun MovableSyncIndicator(
    status: SyncStatus,
    onPendingClick: () -> Unit,
    onFailedClick: () -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    if (status.pending == 0 && status.failed == 0) return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val margin = with(density) { DiviShareDimens.ScreenPadding.toPx() }
        val bottomGap = with(density) { (bottomInset + DiviShareDimens.SpacingMedium).toPx() }
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        var size by remember { mutableStateOf(IntSize.Zero) }
        var placed by remember { mutableStateOf(false) }
        val x = remember { Animatable(0f) }
        val y = remember { Animatable(0f) }

        val left = margin
        val right = (width - size.width - margin).coerceAtLeast(left)
        val top = margin
        val bottom = (height - size.height - bottomGap).coerceAtLeast(top)

        // Starts in the bottom corner; when the space changes it is kept inside it
        LaunchedEffect(size, width, height, bottomGap) {
            if (size == IntSize.Zero) return@LaunchedEffect
            if (!placed) {
                x.snapTo(right)
                y.snapTo(bottom)
                placed = true
            } else {
                x.snapTo(x.value.coerceIn(left, right))
                y.snapTo(y.value.coerceIn(top, bottom))
            }
        }

        fun stickToNearestEdge() {
            val distances = mapOf(
                Edge.LEFT to x.value - left,
                Edge.RIGHT to right - x.value,
                Edge.TOP to y.value - top,
                Edge.BOTTOM to bottom - y.value
            )
            val nearest = distances.minByOrNull { it.value }?.key ?: return
            scope.launch {
                when (nearest) {
                    Edge.LEFT -> x.animateTo(left)
                    Edge.RIGHT -> x.animateTo(right)
                    Edge.TOP -> y.animateTo(top)
                    Edge.BOTTOM -> y.animateTo(bottom)
                }
            }
        }

        SyncStatusIndicator(
            status = status,
            onPendingClick = onPendingClick,
            onFailedClick = onFailedClick,
            modifier = Modifier
                .offset { IntOffset(x.value.roundToInt(), y.value.roundToInt()) }
                .onSizeChanged { size = it }
                .pointerInput(left, right, top, bottom) {
                    detectDragGestures(
                        onDragEnd = ::stickToNearestEdge,
                        onDragCancel = ::stickToNearestEdge,
                        onDrag = { change, drag ->
                            change.consume()
                            scope.launch {
                                x.snapTo((x.value + drag.x).coerceIn(left, right))
                                y.snapTo((y.value + drag.y).coerceIn(top, bottom))
                            }
                        }
                    )
                }
        )
    }
}

private enum class Edge { LEFT, RIGHT, TOP, BOTTOM }

/** What to do with the changes the server refused: try them again or go back to what the server has. */
@Composable
fun SyncFailedDialog(
    failed: Int,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    CustomAlertDialog(
        title = stringResource(Res.string.sync_failed_title),
        description = pluralStringResource(Res.plurals.sync_failed, failed, failed),
        icon = Icons.Default.Warning,
        illustration = Res.drawable.illustration_call_service,
        confirmText = stringResource(Res.string.sync_retry),
        cancelText = stringResource(Res.string.sync_discard),
        onDismiss = onDismiss,
        onConfirm = onRetry,
        onCancel = onDiscard
    )
}
