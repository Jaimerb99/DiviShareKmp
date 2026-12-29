package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** The fingerprint, the face or the code with which the person unlocks their own phone. */
interface DeviceLock {
    /** [onResult] says whether it was them. */
    fun ask(title: String, onResult: (Boolean) -> Unit)
}

/** Null where the device has none, or has not got it set up. */
@Composable
expect fun rememberDeviceLock(): DeviceLock?
