package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.SyncStatus
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.sync_discard
import divishare.composeapp.generated.resources.sync_failed
import divishare.composeapp.generated.resources.sync_pending
import divishare.composeapp.generated.resources.sync_retry
import org.jetbrains.compose.resources.stringResource

/**
 * Tells that changes made on this device have not reached the server: they wait for a connection, or the server
 * refused them and the person chooses between trying again and going back to what the server has.
 */
@Composable
fun SyncStatusBanner(
    status: SyncStatus,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status.pending == 0 && status.failed == 0) return
    val refused = status.failed > 0
    val container = if (refused) MaterialTheme.colorScheme.errorContainer else DiviShareTheme.colors.infoContainer
    val content = if (refused) MaterialTheme.colorScheme.onErrorContainer else DiviShareTheme.colors.onInfoContainer

    Surface(
        modifier = modifier
            .padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall)
            .fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Icon(
                imageVector = if (refused) Icons.Rounded.Warning else Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = if (refused) stringResource(Res.string.sync_failed, status.failed)
                else stringResource(Res.string.sync_pending, status.pending),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (refused) {
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.sync_retry)) }
                TextButton(onClick = onDiscard) { Text(stringResource(Res.string.sync_discard)) }
            }
        }
    }
}
