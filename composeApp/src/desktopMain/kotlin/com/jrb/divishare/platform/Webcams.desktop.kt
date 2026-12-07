package com.jrb.divishare.platform

import com.github.eduramiba.webcamcapture.drivers.NativeDriver
import com.github.sarxos.webcam.Webcam

/** The webcams of the computer, read through the native driver so it also works on Apple Silicon. */
internal object Webcams {

    private val driverReady: Boolean by lazy { runCatching { Webcam.setDriver(NativeDriver()) }.isSuccess }

    /** Looking for cameras can take a moment (and ask for permission), so call it off the main thread. */
    fun isAvailable(): Boolean = default() != null

    fun default(): Webcam? = if (driverReady) runCatching { Webcam.getDefault() }.getOrNull() else null
}
