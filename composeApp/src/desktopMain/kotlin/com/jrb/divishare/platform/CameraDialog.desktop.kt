package com.jrb.divishare.platform

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import com.jrb.divishare.presentation.component.DialogCard
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.photo_camera_failed
import divishare.composeapp.generated.resources.photo_take
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

private const val FRAME_DELAY_MS = 40L

/** Live preview of the webcam with a button to take the picture; [onCaptured] receives it as PNG. */
@Composable
internal fun CameraDialog(onCaptured: (ByteArray) -> Unit, onDismiss: () -> Unit) {
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var latest by remember { mutableStateOf<BufferedImage?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val webcam = Webcams.default()
            if (webcam == null || !runCatching { webcam.open() }.getOrDefault(false)) {
                failed = true
                return@withContext
            }
            try {
                while (true) {
                    ensureActive()
                    webcam.image?.let {
                        latest = it
                        preview = it.toComposeImageBitmap()
                    }
                    delay(FRAME_DELAY_MS)
                }
            } finally {
                runCatching { webcam.close() }
            }
        }
    }

    DialogCard(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(DiviShareDimens.CornerRadius))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            val frame = preview
            when {
                failed -> Text(
                    text = stringResource(Res.string.photo_camera_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(DiviShareDimens.SpacingLarge)
                )
                frame == null -> CircularProgressIndicator()
                else -> Image(
                    bitmap = frame,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall, Alignment.End)
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            Button(
                onClick = { latest?.let { onCaptured(it.centerSquare().toPng()) } },
                enabled = latest != null && !failed,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(Res.string.photo_take))
            }
        }
    }
}

// The avatar is square, so the picture is the middle square of what the camera sees
private fun BufferedImage.centerSquare(): BufferedImage {
    val side = minOf(width, height)
    return getSubimage((width - side) / 2, (height - side) / 2, side, side)
}

private fun BufferedImage.toPng(): ByteArray =
    ByteArrayOutputStream().use { output ->
        ImageIO.write(this, "png", output)
        output.toByteArray()
    }
