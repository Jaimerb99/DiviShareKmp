package com.jrb.divishare.presentation.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

private const val SHAKE_DURATION_MS = 400
private const val SHAKE_AMPLITUDE = 10f

/** Shakes sideways, and vibrates where the device can, every time [trigger] changes; 0 means it has not been asked to. */
@Composable
fun Modifier.shake(trigger: Int): Modifier {
    val offset = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        offset.snapTo(0f)
        offset.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = SHAKE_DURATION_MS
                -SHAKE_AMPLITUDE at SHAKE_DURATION_MS / 8
                SHAKE_AMPLITUDE at SHAKE_DURATION_MS * 3 / 8
                -SHAKE_AMPLITUDE / 2 at SHAKE_DURATION_MS * 5 / 8
                SHAKE_AMPLITUDE / 2 at SHAKE_DURATION_MS * 7 / 8
            }
        )
    }
    return offset(x = offset.value.dp)
}
