package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.photo_camera_failed
import divishare.composeapp.generated.resources.photo_take
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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

/**
 * Gallery: the file chooser of the browser (on a phone it also offers the camera). Camera: when the device has one,
 * the browser asks for permission and shows a live preview over the page, as the desktop version does. The camera
 * needs a secure page (https, or localhost while developing).
 */
@Composable
actual fun rememberImagePicker(onImagePicked: (ByteArray) -> Unit): ImagePicker {
    val currentCallback by rememberUpdatedState(onImagePicked)
    val takeLabel by rememberUpdatedState(stringResource(Res.string.photo_take))
    val cancelLabel by rememberUpdatedState(stringResource(Res.string.cancel))
    val failedLabel by rememberUpdatedState(stringResource(Res.string.photo_camera_failed))
    var hasCamera by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        detectCamera { answer -> hasCamera = answer.toString() == "yes" }
    }

    return remember {
        object : ImagePicker {
            override val canTakePhoto: Boolean get() = hasCamera

            override fun pickFromGallery() {
                chooseImageFile { dataUrl ->
                    decodeDataUrl(dataUrl.toString())?.let { currentCallback(it) }
                }
            }

            override fun takePhoto() {
                openCamera(takeLabel, cancelLabel, failedLabel) { dataUrl ->
                    decodeDataUrl(dataUrl.toString())?.let { currentCallback(it) }
                }
            }
        }
    }
}

// Tells whether the device has a camera and the page may use it ("yes" or "no"). Asking does not show any prompt.
@JsFun(
    """(onResult) => {
        try {
            const media = navigator.mediaDevices;
            if (!window.isSecureContext || !media || !media.enumerateDevices || !media.getUserMedia) {
                onResult('no');
                return;
            }
            media.enumerateDevices()
                .then((devices) => onResult(devices.some((device) => device.kind === 'videoinput') ? 'yes' : 'no'))
                .catch(() => onResult('no'));
        } catch (e) {
            onResult('no');
        }
    }"""
)
private external fun detectCamera(onResult: (JsString) -> Unit)

// Shows the camera over the page (the browser asks for permission) and hands the shot over as a data: address
@JsFun(
    """(takeLabel, cancelLabel, failedLabel, onCaptured) => {
        const overlay = document.createElement('div');
        overlay.style.cssText = 'position:fixed;inset:0;z-index:2147483647;background:rgba(0,0,0,0.92);display:flex;' +
            'flex-direction:column;align-items:center;justify-content:center;gap:16px;padding:16px;box-sizing:border-box;' +
            'font-family:system-ui,sans-serif;color:#fff';

        const video = document.createElement('video');
        video.autoplay = true;
        video.playsInline = true;
        video.muted = true;
        video.style.cssText = 'max-width:100%;max-height:calc(100% - 96px);border-radius:12px;background:#111';

        const message = document.createElement('div');
        message.textContent = failedLabel;
        message.style.cssText = 'display:none;font-size:16px;text-align:center';

        const bar = document.createElement('div');
        bar.style.cssText = 'display:flex;gap:12px';
        const buttonStyle = 'border:0;border-radius:24px;padding:12px 24px;font-size:16px;cursor:pointer';
        const cancel = document.createElement('button');
        cancel.textContent = cancelLabel;
        cancel.style.cssText = buttonStyle + ';background:#444;color:#fff';
        const shoot = document.createElement('button');
        shoot.textContent = takeLabel;
        shoot.disabled = true;
        shoot.style.cssText = buttonStyle + ';background:#fff;color:#000';
        bar.appendChild(cancel);
        bar.appendChild(shoot);
        overlay.appendChild(video);
        overlay.appendChild(message);
        overlay.appendChild(bar);

        let stream = null;
        let closed = false;
        const close = () => {
            closed = true;
            if (stream) stream.getTracks().forEach((track) => track.stop());
            document.removeEventListener('keydown', onKey, true);
            overlay.remove();
        };
        const onKey = (event) => {
            if (event.key === 'Escape') {
                event.stopPropagation();
                close();
            }
        };
        document.addEventListener('keydown', onKey, true);

        cancel.onclick = close;
        shoot.onclick = () => {
            const width = video.videoWidth;
            const height = video.videoHeight;
            if (!width || !height) return;
            const canvas = document.createElement('canvas');
            canvas.width = width;
            canvas.height = height;
            canvas.getContext('2d').drawImage(video, 0, 0, width, height);
            const dataUrl = canvas.toDataURL('image/jpeg', 0.92);
            close();
            onCaptured(dataUrl);
        };

        document.body.appendChild(overlay);

        navigator.mediaDevices.getUserMedia({ video: true, audio: false })
            .then((opened) => {
                // Closed while the browser was asking for permission: the camera must not stay on
                if (closed) {
                    opened.getTracks().forEach((track) => track.stop());
                    return;
                }
                stream = opened;
                video.srcObject = opened;
                shoot.disabled = false;
            })
            .catch(() => {
                if (closed) return;
                video.style.display = 'none';
                shoot.style.display = 'none';
                message.style.display = 'block';
            });
    }"""
)
private external fun openCamera(
    takeLabel: String,
    cancelLabel: String,
    failedLabel: String,
    onCaptured: (JsString) -> Unit
)

// Opens the file chooser (this must run inside a click) and hands the chosen picture over as a data: address
@JsFun(
    """(onChosen) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = 'image/*';
        input.onchange = () => {
            const file = input.files && input.files[0];
            if (!file) return;
            const reader = new FileReader();
            reader.onload = () => onChosen(String(reader.result));
            reader.readAsDataURL(file);
        };
        input.click();
    }"""
)
private external fun chooseImageFile(onChosen: (JsString) -> Unit)

@OptIn(ExperimentalEncodingApi::class)
private fun decodeDataUrl(dataUrl: String): ByteArray? {
    val base64 = dataUrl.substringAfter("base64,", missingDelimiterValue = "")
    if (base64.isEmpty()) return null
    return runCatching { Base64.decode(base64) }.getOrNull()
}
