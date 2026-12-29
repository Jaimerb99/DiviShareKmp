package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import java.awt.FileDialog
import java.awt.Frame
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val ImageExtensions = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")

// Skia (the same engine that draws the app) decodes, scales and encodes the picture; no other library is needed
actual fun compressImage(source: ByteArray, maxSide: Int, quality: Int): ByteArray? =
    // JPEG has no transparency: the picture is drawn over white
    redraw(source, maxSide)?.encodeToData(EncodedImageFormat.JPEG, quality)?.bytes

actual fun rotateImage(source: ByteArray, quarters: Int, quality: Int): ByteArray? {
    val original = runCatching { Image.makeFromEncoded(source) }.getOrNull() ?: return null
    val width = original.width.toFloat()
    val height = original.height.toFloat()
    val isOnItsSide = quarters % 2 != 0
    val surface = if (isOnItsSide) Surface.makeRasterN32Premul(original.height, original.width) else Surface.makeRasterN32Premul(original.width, original.height)
    surface.canvas.apply {
        clear(WHITE)
        // Turned around the middle of the new picture
        translate(surface.width / 2f, surface.height / 2f)
        rotate(quarters * 90f)
        drawImage(original, -width / 2, -height / 2)
    }
    return surface.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG, quality)?.bytes
}

private fun redraw(source: ByteArray, maxSide: Int): Image? {
    val original = runCatching { Image.makeFromEncoded(source) }.getOrNull() ?: return null

    val scale = min(1.0, maxSide.toDouble() / max(original.width, original.height))
    val width = max(1, (original.width * scale).roundToInt())
    val height = max(1, (original.height * scale).roundToInt())

    val surface = Surface.makeRasterN32Premul(width, height)
    surface.canvas.clear(WHITE)
    surface.canvas.drawImageRect(
        original,
        Rect.makeWH(original.width.toFloat(), original.height.toFloat()),
        Rect.makeWH(width.toFloat(), height.toFloat()),
        FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE),
        null,
        true
    )
    return surface.makeImageSnapshot()
}

private const val WHITE = 0xFFFFFFFF.toInt()

@Composable
actual fun rememberImagePicker(onImagePicked: (ByteArray) -> Unit): ImagePicker {
    val scope = rememberCoroutineScope()
    val currentCallback by rememberUpdatedState(onImagePicked)

    // The option to take a photo only appears once a camera has been found
    var hasCamera by remember { mutableStateOf(false) }
    var showCamera by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { hasCamera = withContext(Dispatchers.IO) { Webcams.isAvailable() } }

    if (showCamera) {
        CameraDialog(
            onCaptured = { bytes ->
                showCamera = false
                currentCallback(bytes)
            },
            onDismiss = { showCamera = false }
        )
    }

    return remember {
        object : ImagePicker {
            override val canTakePhoto: Boolean get() = hasCamera

            override fun pickFromGallery() {
                scope.launch {
                    val bytes = withContext(Dispatchers.IO) { chooseImageFile() }
                    if (bytes != null) currentCallback(bytes)
                }
            }

            override fun takePhoto() {
                showCamera = true
            }
        }
    }
}

private fun chooseImageFile(): ByteArray? {
    val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD).apply {
        setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in ImageExtensions }
        isVisible = true
    }
    val name = dialog.file ?: return null
    return runCatching { java.io.File(dialog.directory, name).readBytes() }.getOrNull()
}
