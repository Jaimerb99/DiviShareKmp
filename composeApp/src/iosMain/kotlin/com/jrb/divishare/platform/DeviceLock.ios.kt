@file:OptIn(ExperimentalForeignApi::class)

package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Face ID or Touch ID, with the code of the phone as a way out. */
@Composable
actual fun rememberDeviceLock(): DeviceLock? = remember {
    if (!LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)) null else object : DeviceLock {
        override fun ask(title: String, onResult: (Boolean) -> Unit) {
            LAContext().evaluatePolicy(LAPolicyDeviceOwnerAuthentication, localizedReason = title) { isThem, _ ->
                dispatch_async(dispatch_get_main_queue()) { onResult(isThem) }
            }
        }
    }
}
