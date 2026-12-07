package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.presentation.component.ApproximateAmount
import com.jrb.divishare.presentation.component.DialogCard
import com.jrb.divishare.presentation.component.NumberStepper
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.invite_current
import divishare.composeapp.generated.resources.invite_generate
import divishare.composeapp.generated.resources.invite_replace_warning
import divishare.composeapp.generated.resources.invite_close
import divishare.composeapp.generated.resources.invite_title
import divishare.composeapp.generated.resources.invite_uses_label
import divishare.composeapp.generated.resources.balance_all_settled
import divishare.composeapp.generated.resources.balance_checking
import divishare.composeapp.generated.resources.balance_corrected
import divishare.composeapp.generated.resources.balance_offline
import divishare.composeapp.generated.resources.balance_verified
import divishare.composeapp.generated.resources.mark_as_paid
import divishare.composeapp.generated.resources.mark_as_waived
import divishare.composeapp.generated.resources.transfer_pays
import org.jetbrains.compose.resources.stringResource


private val StatusIconSize = 16.dp

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primary,
            modifier = Modifier.padding(end = DiviShareDimens.SpacingSmall)
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = primary.copy(alpha = 0.5f))
    }
}

/** The result of checking the balance with the server, as a small fulfilled-or-not status: icon and colors tell it apart. */
@Composable
fun BalanceStatusPill(status: BalanceStatus) {
    val colors = DiviShareTheme.colors
    val scheme = MaterialTheme.colorScheme
    val (container, content, icon) = when (status) {
        BalanceStatus.CHECKING -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, null)
        BalanceStatus.VERIFIED -> Triple(colors.successContainer, colors.onSuccessContainer, Icons.Default.CheckCircle)
        BalanceStatus.CORRECTED -> Triple(colors.warningContainer, colors.onWarningContainer, Icons.Default.Warning)
        BalanceStatus.OFFLINE -> Triple(scheme.errorContainer, scheme.onErrorContainer, Icons.Default.Error)
    }

    Surface(shape = CircleShape, color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            if (icon == null) {
                CircularProgressIndicator(modifier = Modifier.size(StatusIconSize), strokeWidth = 2.dp, color = content)
            } else {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(StatusIconSize))
            }
            Text(
                text = stringResource(
                    when (status) {
                        BalanceStatus.CHECKING -> Res.string.balance_checking
                        BalanceStatus.VERIFIED -> Res.string.balance_verified
                        BalanceStatus.CORRECTED -> Res.string.balance_corrected
                        BalanceStatus.OFFLINE -> Res.string.balance_offline
                    }
                ),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun AllSettledMessage() {
    Text(
        text = stringResource(Res.string.balance_all_settled),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun InvitationDialog(
    state: ProjectUiState,
    onUsesChanged: (Int?) -> Unit,
    onGenerate: () -> Unit,
    onDismiss: () -> Unit
) {
    val invitation = state.invitation

    DialogCard(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(Res.string.invite_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        if (invitation == null) {
            Text(
                text = stringResource(Res.string.invite_uses_label),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            NumberStepper(value = state.invitationMaxUses, range = INVITATION_USES_RANGE, onValueChange = onUsesChanged)
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
            Text(
                text = stringResource(Res.string.invite_replace_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
            TextButtonBox(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.invite_generate),
                enabled = state.invitationMaxUses != null && !state.isCreatingInvitation,
                fontSize = 16,
                onClick = onGenerate
            )
        } else {
            SelectionContainer {
                Text(
                    text = invitation.code,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(Res.string.invite_current, invitation.maxUses.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.invite_close)) }
    }
}
