package com.jrb.divishare.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jrb.divishare.platform.DeviceLock
import com.jrb.divishare.platform.rememberDeviceLock
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.nowMillis
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.lock_open
import divishare.composeapp.generated.resources.lock_text
import divishare.composeapp.generated.resources.logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Going out for a moment, to copy something or take a picture, does not close it again
private const val GRACE_MS = 60_000L

/**
 * Covers the app until the person shows that the phone is theirs. The app stays underneath as it was, so nothing being
 * written is lost.
 */
@Composable
fun AppLock(isOn: Boolean, content: @Composable () -> Unit) {
    val lock = rememberDeviceLock()
    var isLocked by rememberSaveable { mutableStateOf(isOn) }
    var leftAt by rememberSaveable { mutableLongStateOf(0L) }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { leftAt = nowMillis() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { if (isOn && leftAt > 0 && nowMillis() - leftAt > GRACE_MS) isLocked = true }

    content()
    // Without a code on the phone there is nothing to ask for, and it must not leave its owner outside
    if (isOn && isLocked && lock != null) LockedScreen(lock) { isLocked = false }
}

@Composable
private fun LockedScreen(lock: DeviceLock, onOpen: () -> Unit) {
    val reason = stringResource(Res.string.lock_text)
    var isAsking by remember { mutableStateOf(false) }
    fun ask() {
        if (isAsking) return
        isAsking = true
        lock.ask(reason) { isThem ->
            isAsking = false
            if (isThem) onOpen()
        }
    }
    LaunchedEffect(Unit) { ask() }

    // A window of its own: a sheet that was open would be drawn over anything else
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge, Alignment.CenterVertically)
            ) {
                Image(painterResource(Res.drawable.logo), contentDescription = null, modifier = Modifier.size(96.dp))
                Text(reason, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButtonBox(text = stringResource(Res.string.lock_open), onClick = ::ask)
            }
        }
    }
}
