package com.jrb.divishare.platform

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

// It asks by itself every so often (sync/NoticeWorker.kt), and at once when Firebase wakes it up (NoticeAlarm)
actual fun createPushGateway(): PushGateway? = null

@Composable
actual fun rememberNoticePermission(onResult: (Boolean) -> Unit): () -> Unit {
    val current by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { current(it) }
    // If it was already given, the system answers at once without showing anything
    return { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else current(true) }
}
