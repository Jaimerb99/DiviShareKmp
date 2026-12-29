package com.jrb.divishare.platform

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** The screen of the system itself: the fingerprint or the face when there is one, and always the code as a way out. */
@Composable
actual fun rememberDeviceLock(): DeviceLock? {
    val context = LocalContext.current
    val keyguard = remember(context) { context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager }
    var answer by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        answer?.invoke(result.resultCode == Activity.RESULT_OK)
        answer = null
    }
    if (!keyguard.isDeviceSecure) return null
    return remember(launcher) {
        object : DeviceLock {
            override fun ask(title: String, onResult: (Boolean) -> Unit) {
                @Suppress("DEPRECATION")
                val screen = keyguard.createConfirmDeviceCredentialIntent(title, null)
                // The code was taken off the phone meanwhile: there is nothing to ask for
                if (screen == null) onResult(true) else {
                    answer = onResult
                    launcher.launch(screen)
                }
            }
        }
    }
}
