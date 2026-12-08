package com.jrb.divishare.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.resolve
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme

enum class FeedbackType { SUCCESS, ERROR, INFO }

private val SnackbarMaxWidth = 480.dp

private class FeedbackVisuals(
    override val message: String,
    val type: FeedbackType
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration =
        if (type == FeedbackType.ERROR) SnackbarDuration.Long else SnackbarDuration.Short
}

/** Suspends until the snackbar is dismissed, so call it from its own coroutine. */
suspend fun SnackbarHostState.showFeedback(message: UiText, type: FeedbackType) {
    showSnackbar(FeedbackVisuals(message.resolve(), type))
}

@Composable
fun BoxScope.FeedbackSnackbarHost(hostState: SnackbarHostState) {
    // Above the floating bottom bar when there is one, and above the keyboard and the system bars otherwise
    val safeInsets = WindowInsets.safeDrawing
    val systemBottom = with(LocalDensity.current) { safeInsets.getBottom(this).toDp() }
    SnackbarHost(
        hostState = hostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(bottom = maxOf(systemBottom, LocalBottomBarInset.current))
    ) { data ->
        FeedbackBanner(
            message = data.visuals.message,
            type = (data.visuals as? FeedbackVisuals)?.type ?: FeedbackType.SUCCESS,
            onClick = data::dismiss
        )
    }
}

@Composable
private fun FeedbackBanner(
    message: String,
    type: FeedbackType,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall)
            .widthIn(max = SnackbarMaxWidth)
            .fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = type.containerColor(),
        contentColor = type.contentColor(),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(imageVector = type.icon(), contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun FeedbackDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    type: FeedbackType = FeedbackType.SUCCESS
) {
    DialogCard(onDismissRequest = onConfirm) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(type.containerColor(), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = type.icon(),
                contentDescription = null,
                tint = type.contentColor(),
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        TextButtonBox(
            modifier = Modifier.fillMaxWidth(),
            text = confirmText,
            onClick = onConfirm
        )
    }
}

@Composable
private fun FeedbackType.containerColor(): Color = when (this) {
    FeedbackType.SUCCESS -> MaterialTheme.colorScheme.primary
    FeedbackType.ERROR -> MaterialTheme.colorScheme.error
    FeedbackType.INFO -> DiviShareTheme.colors.infoContainer
}

@Composable
private fun FeedbackType.contentColor(): Color = when (this) {
    FeedbackType.SUCCESS -> MaterialTheme.colorScheme.onPrimary
    FeedbackType.ERROR -> MaterialTheme.colorScheme.onError
    FeedbackType.INFO -> DiviShareTheme.colors.onInfoContainer
}

private fun FeedbackType.icon(): ImageVector = when (this) {
    FeedbackType.SUCCESS -> Icons.Rounded.CheckCircle
    FeedbackType.ERROR -> Icons.Rounded.Warning
    FeedbackType.INFO -> Icons.Rounded.Info
}