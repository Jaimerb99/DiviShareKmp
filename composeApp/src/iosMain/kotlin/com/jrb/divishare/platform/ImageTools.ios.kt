@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGContextRotateCTM
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

private const val QUALITY_SCALE = 100.0
private const val ORIGINAL_QUALITY = 0.9

internal fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

internal fun NSData.toByteArray(): ByteArray {
    val result = ByteArray(length.toInt())
    if (result.isNotEmpty()) result.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return result
}

actual fun compressImage(source: ByteArray, maxSide: Int, quality: Int): ByteArray? {
    val image = UIImage(data = source.toNSData()) ?: return null
    val (width, height) = image.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null

    val scale = min(1.0, maxSide / max(width, height))
    val target = CGSizeMake(width * scale, height * scale)

    // Drawing applies the orientation of the picture; a scale of 1 keeps the size in real pixels
    val format = UIGraphicsImageRendererFormat.defaultFormat().apply { this.scale = 1.0 }
    val renderer = UIGraphicsImageRenderer(size = target, format = format)
    val redrawn = renderer.imageWithActions {
        image.drawInRect(CGRectMake(0.0, 0.0, width * scale, height * scale))
    }
    return UIImageJPEGRepresentation(redrawn, quality / QUALITY_SCALE)?.toByteArray()
}

actual fun rotateImage(source: ByteArray, quarters: Int, quality: Int): ByteArray? {
    val image = UIImage(data = source.toNSData()) ?: return null
    val (width, height) = image.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null
    val isOnItsSide = quarters % 2 != 0
    val target = if (isOnItsSide) CGSizeMake(height, width) else CGSizeMake(width, height)

    val format = UIGraphicsImageRendererFormat.defaultFormat().apply { this.scale = 1.0 }
    val turned = UIGraphicsImageRenderer(size = target, format = format).imageWithActions { renderer ->
        val context = renderer?.CGContext
        // Turned around the middle of the new picture
        CGContextTranslateCTM(context, (if (isOnItsSide) height else width) / 2, (if (isOnItsSide) width else height) / 2)
        CGContextRotateCTM(context, quarters * PI / 2)
        image.drawInRect(CGRectMake(-width / 2, -height / 2, width, height))
    }
    return UIImageJPEGRepresentation(turned, quality / QUALITY_SCALE)?.toByteArray()
}

@Composable
actual fun rememberImagePicker(onImagePicked: (ByteArray) -> Unit): ImagePicker {
    val currentCallback by rememberUpdatedState(onImagePicked)
    return remember { IosImagePicker { currentCallback(it) } }
}

private class IosImagePicker(onPicked: (ByteArray) -> Unit) : ImagePicker {

    // The controller only keeps a weak reference to its delegate, so it lives here
    private val pickerDelegate = PickerDelegate(onPicked)

    override val canTakePhoto: Boolean
        get() = UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

    override fun pickFromGallery() = present(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary)

    override fun takePhoto() = present(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

    private fun present(source: UIImagePickerControllerSourceType) {
        val controller = UIImagePickerController()
        controller.sourceType = source
        controller.delegate = pickerDelegate
        topViewController()?.presentViewController(controller, animated = true, completion = null)
    }
}

/** Whatever is on top: a picker or a share sheet can only be presented over it. */
internal fun topViewController(): UIViewController? {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val keyWindow = scene?.windows?.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow
    var top = keyWindow?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}

private class PickerDelegate(
    private val onPicked: (ByteArray) -> Unit
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {

    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage ?: return
        UIImageJPEGRepresentation(image, ORIGINAL_QUALITY)?.let { onPicked(it.toByteArray()) }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
    }
}
