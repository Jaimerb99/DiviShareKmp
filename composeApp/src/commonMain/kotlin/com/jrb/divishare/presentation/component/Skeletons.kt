package com.jrb.divishare.presentation.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens

private const val PULSE_MIN_ALPHA = 0.4f
private const val PULSE_MAX_ALPHA = 1f
private const val PULSE_MILLIS = 900

/** Shape of a group card that pulses softly while the real list is loading. */
@Composable
fun GroupItemSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = PULSE_MIN_ALPHA,
        targetValue = PULSE_MAX_ALPHA,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
        label = "skeleton-alpha"
    )
    val block = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(55.dp),
                shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
                color = block
            ) {}
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DiviShareDimens.SpacingMedium),
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(16.dp),
                    shape = RoundedCornerShape(DiviShareDimens.SpacingSmall),
                    color = block
                ) {}
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .height(12.dp),
                    shape = RoundedCornerShape(DiviShareDimens.SpacingSmall),
                    color = block
                ) {}
            }
        }
    }
}
