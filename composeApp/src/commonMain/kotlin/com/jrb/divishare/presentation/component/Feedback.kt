package com.jrb.divishare.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.resolve
import com.jrb.divishare.presentation.theme.DiviShareDimens

enum class FeedbackType { SUCCESS, ERROR }

private val snackbarMaxWidth = 480.dp
private val dialogMaxWidth = 420.dp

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
    SnackbarHost(
        hostState = hostState,
        modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding()
    ) { data ->
        val visuals = data.visuals as? FeedbackVisuals
        FeedbackBanner(
            message = data.visuals.message,
            type = visuals?.type ?: FeedbackType.SUCCESS,
            modifier = Modifier.clickable { data.dismiss() }
        )
    }
}

@Composable
private fun FeedbackBanner(
    message: String,
    type: FeedbackType,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(DiviShareDimens.CornerRadius)
    val containerColor = type.containerColor()
    val contentColor = type.contentColor()

    Row(
        modifier = Modifier
            .padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall)
            .widthIn(max = snackbarMaxWidth)
            .fillMaxWidth()
            .shadow(elevation = 6.dp, shape = shape)
            .background(containerColor)
            .then(modifier)
            .padding(horizontal = DiviShareDimens.SpacingMedium, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = type.icon(),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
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
    Dialog(
        onDismissRequest = onConfirm,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .padding(DiviShareDimens.SpacingLarge)
                .widthIn(max = dialogMaxWidth)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(DiviShareDimens.SpacingLarge)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

                TextButtonBox(
                    modifier = Modifier.fillMaxWidth().height(DiviShareDimens.ButtonHeight),
                    text = confirmText,
                    onClick = onConfirm
                )
            }
        }
    }
}

@Composable
private fun FeedbackType.containerColor(): Color = when (this) {
    FeedbackType.SUCCESS -> MaterialTheme.colorScheme.primary
    FeedbackType.ERROR -> MaterialTheme.colorScheme.error
}

@Composable
private fun FeedbackType.contentColor(): Color = when (this) {
    FeedbackType.SUCCESS -> MaterialTheme.colorScheme.onPrimary
    FeedbackType.ERROR -> MaterialTheme.colorScheme.onError
}

private fun FeedbackType.icon(): ImageVector = when (this) {
    FeedbackType.SUCCESS -> Icons.Rounded.CheckCircle
    FeedbackType.ERROR -> Icons.Rounded.Warning
}