package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.expense_receipt_close
import divishare.composeapp.generated.resources.expense_receipt_rotate
import divishare.composeapp.generated.resources.expense_receipt_title
import org.jetbrains.compose.resources.stringResource

private const val MAX_ZOOM = 6f
private const val DOUBLE_TAP_ZOOM = 3f

// The whole picture over the screen, to look at it closely: pinch or double tap to zoom, drag to move around it
@Composable
internal fun ReceiptViewer(model: Any?, onDismiss: () -> Unit, isRotating: Boolean = false, onRotate: (() -> Unit)? = null) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }

    // The picture cannot be dragged further than its own edges
    fun limited(candidate: Offset, zoom: Float): Offset {
        val maxX = box.width * (zoom - 1f) / 2f
        val maxY = box.height * (zoom - 1f) / 2f
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    BrowserBackCloses(onDismiss)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .onSizeChanged { box = it }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = if (scale > 1f) 1f else DOUBLE_TAP_ZOOM
                        offset = Offset.Zero
                    })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
                        offset = limited(offset + pan * scale, scale)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(Res.string.expense_receipt_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(DiviShareDimens.SpacingSmall)
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)
            )
            if (onRotate != null) {
                IconButton(
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                        onRotate()
                    },
                    enabled = !isRotating,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(DiviShareDimens.SpacingSmall)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = stringResource(Res.string.expense_receipt_rotate), tint = Color.White)
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(DiviShareDimens.SpacingSmall)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.expense_receipt_close),
                    tint = Color.White
                )
            }
        }
    }
}

