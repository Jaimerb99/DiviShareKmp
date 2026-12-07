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
import java.awt.FileDialog
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val QUALITY_SCALE = 100f
private val ImageExtensions = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")

actual fun compressImage(source: ByteArray, maxSide: Int, quality: Int): ByteArray? {
    val original = runCatching { ImageIO.read(ByteArrayInputStream(source)) }.getOrNull() ?: return null

    val scale = min(1.0, maxSide.toDouble() / max(original.width, original.height))
    val width = max(1, (original.width * scale).roundToInt())
    val height = max(1, (original.height * scale).roundToInt())

    // JPEG has no transparency: the picture is drawn over white in an RGB image
    val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    scaled.createGraphics().apply {
        setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        color = java.awt.Color.WHITE
        fillRect(0, 0, width, height)
        drawImage(original, 0, 0, width, height, null)
        dispose()
    }

    val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
    val params = writer.defaultWriteParam.apply {
        compressionMode = ImageWriteParam.MODE_EXPLICIT
        compressionQuality = quality / QUALITY_SCALE
    }
    return ByteArrayOutputStream().use { output ->
        ImageIO.createImageOutputStream(output).use { stream ->
            writer.output = stream
            writer.write(null, IIOImage(scaled, null, null), params)
        }
        writer.dispose()
        output.toByteArray()
    }
}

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
