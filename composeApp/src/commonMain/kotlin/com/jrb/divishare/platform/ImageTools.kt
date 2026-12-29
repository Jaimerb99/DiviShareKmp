package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/**
 * Scales the image down so its longest side is at most [maxSide] pixels, applies its orientation and
 * re-encodes it as JPEG. Returns null when [source] is not an image the platform can read.
 */
expect fun compressImage(source: ByteArray, maxSide: Int, quality: Int): ByteArray?

/** Turns the image a quarter clockwise, [quarters] times, and encodes it as JPEG. Null when it cannot be read. */
expect fun rotateImage(source: ByteArray, quarters: Int, quality: Int): ByteArray?

interface ImagePicker {
    /** False on devices without a camera (some computers). */
    val canTakePhoto: Boolean

    fun pickFromGallery()

    fun takePhoto()
}

/** [onImagePicked] receives the bytes of the chosen or taken picture, in whatever format the platform gave. */
@Composable
expect fun rememberImagePicker(onImagePicked: (ByteArray) -> Unit): ImagePicker
