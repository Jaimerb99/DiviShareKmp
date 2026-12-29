package com.jrb.divishare.platform

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min

private const val CAMERA_FOLDER = "camera"
private const val CAMERA_FILE = "photo.jpg"
private const val FILE_PROVIDER_SUFFIX = ".fileprovider"
private const val ROTATE_90 = 90
private const val ROTATE_180 = 180
private const val ROTATE_270 = 270

actual fun compressImage(source: ByteArray, maxSide: Int, quality: Int): ByteArray? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // Decoding at a power-of-two fraction first keeps big camera pictures from filling the memory
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = BitmapFactory.decodeByteArray(source, 0, source.size, options) ?: return null

    val scale = min(1f, maxSide.toFloat() / max(decoded.width, decoded.height))
    val matrix = Matrix().apply {
        postRotate(exifRotation(source).toFloat())
        postScale(scale, scale)
    }
    val result = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

    return ByteArrayOutputStream().use { output ->
        result.compress(Bitmap.CompressFormat.JPEG, quality, output)
        output.toByteArray()
    }
}

actual fun rotateImage(source: ByteArray, quarters: Int, quality: Int): ByteArray? {
    val decoded = BitmapFactory.decodeByteArray(source, 0, source.size) ?: return null
    val matrix = Matrix().apply { postRotate((exifRotation(source) + quarters * ROTATE_90).toFloat()) }
    val turned = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    return ByteArrayOutputStream().use { output ->
        turned.compress(Bitmap.CompressFormat.JPEG, quality, output)
        output.toByteArray()
    }
}

private fun exifRotation(source: ByteArray): Int {
    val orientation = runCatching {
        ExifInterface(ByteArrayInputStream(source))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> ROTATE_90
        ExifInterface.ORIENTATION_ROTATE_180 -> ROTATE_180
        ExifInterface.ORIENTATION_ROTATE_270 -> ROTATE_270
        else -> 0
    }
}

@Composable
actual fun rememberImagePicker(onImagePicked: (ByteArray) -> Unit): ImagePicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentCallback by rememberUpdatedState(onImagePicked)
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    fun deliver(uri: Uri) {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes != null) currentCallback(bytes)
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(::deliver)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) cameraUri?.let(::deliver)
    }

    return remember(context) {
        object : ImagePicker {
            override val canTakePhoto: Boolean =
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

            override fun pickFromGallery() {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }

            override fun takePhoto() {
                val uri = cameraFileUri(context)
                cameraUri = uri
                camera.launch(uri)
            }
        }
    }
}

private fun cameraFileUri(context: Context): Uri {
    val folder = File(context.cacheDir, CAMERA_FOLDER).apply { mkdirs() }
    return FileProvider.getUriForFile(context, context.packageName + FILE_PROVIDER_SUFFIX, File(folder, CAMERA_FILE))
}
