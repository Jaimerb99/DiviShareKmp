package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.platform.copyPlainText
import com.jrb.divishare.platform.rememberTextSharer
import com.jrb.divishare.presentation.component.DialogCard
import com.jrb.divishare.presentation.component.NumberStepper
import com.jrb.divishare.presentation.component.QrImage
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatMillisWithTime
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.balance_all_settled
import divishare.composeapp.generated.resources.balance_checking
import divishare.composeapp.generated.resources.balance_corrected
import divishare.composeapp.generated.resources.balance_no_network
import divishare.composeapp.generated.resources.balance_verified
import divishare.composeapp.generated.resources.invite_change_uses
import divishare.composeapp.generated.resources.invite_close
import divishare.composeapp.generated.resources.invite_code_copied
import divishare.composeapp.generated.resources.invite_copy_code
import divishare.composeapp.generated.resources.invite_generate
import divishare.composeapp.generated.resources.invite_qr
import divishare.composeapp.generated.resources.invite_replace_warning
import divishare.composeapp.generated.resources.invite_share
import divishare.composeapp.generated.resources.invite_text
import divishare.composeapp.generated.resources.invite_title
import divishare.composeapp.generated.resources.invite_until
import divishare.composeapp.generated.resources.invite_uses_label
import divishare.composeapp.generated.resources.sync_pending_desc
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource


private val SmallestTitle = 14.sp
private val StatusIconSize = 18.dp
private val StatusChipSize = 32.dp

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primary,
            // Large letters are made to fit: the word would be broken in two
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = SmallestTitle, maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
            modifier = Modifier.padding(end = DiviShareDimens.SpacingSmall)
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = primary.copy(alpha = 0.5f))
    }
}

/**
 * Whether the balance can be trusted, as a small round mark: the icon and its color tell it apart without taking room from
 * the name of the group, and tapping it says it in words.
 */
@Composable
fun BalanceStatusChip(status: BalanceStatus, onClick: () -> Unit) {
    val colors = DiviShareTheme.colors
    val scheme = MaterialTheme.colorScheme
    val (container, content, icon) = when (status) {
        BalanceStatus.CHECKING -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, null)
        BalanceStatus.VERIFIED -> Triple(colors.successContainer, colors.onSuccessContainer, Icons.Default.CheckCircle)
        BalanceStatus.CORRECTED -> Triple(colors.warningContainer, colors.onWarningContainer, Icons.Default.Warning)
        BalanceStatus.OFFLINE -> Triple(colors.warningContainer, colors.onWarningContainer, Icons.Default.WifiOff)
        BalanceStatus.PENDING -> Triple(colors.infoContainer, colors.onInfoContainer, Icons.Default.CloudUpload)
    }

    Surface(onClick = onClick, shape = CircleShape, color = container, contentColor = content) {
        Box(modifier = Modifier.size(StatusChipSize), contentAlignment = Alignment.Center) {
            if (icon == null) {
                CircularProgressIndicator(modifier = Modifier.size(StatusIconSize), strokeWidth = 2.dp, color = content)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(
                        when (status) {
                            BalanceStatus.CHECKING -> Res.string.balance_checking
                            BalanceStatus.VERIFIED -> Res.string.balance_verified
                            BalanceStatus.CORRECTED -> Res.string.balance_corrected
                            BalanceStatus.OFFLINE -> Res.string.balance_no_network
                            BalanceStatus.PENDING -> Res.string.sync_pending_desc
                        }
                    ),
                    modifier = Modifier.size(StatusIconSize)
                )
            }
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

private const val COPIED_FEEDBACK_MS = 2000L

// The icon turns into a check for a moment so the copy is noticed
@Composable
private fun CopyCodeButton(code: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_FEEDBACK_MS)
            copied = false
        }
    }
    IconButton(onClick = {
        scope.launch {
            clipboard.copyPlainText(code)
            copied = true
        }
    }) {
        Icon(
            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
            contentDescription = stringResource(if (copied) Res.string.invite_code_copied else Res.string.invite_copy_code),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun InvitationDialog(
    state: ProjectUiState,
    onUsesChanged: (Int?) -> Unit,
    onGenerate: () -> Unit,
    onChooseUses: () -> Unit,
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

        if (invitation == null && !state.isChoosingUses) {
            CircularProgressIndicator(modifier = Modifier.padding(DiviShareDimens.SpacingLarge))
        } else if (invitation == null || state.isChoosingUses) {
            Text(
                text = stringResource(Res.string.invite_uses_label),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            NumberStepper(value = state.invitationMaxUses, range = INVITATION_USES_RANGE, onValueChange = onUsesChanged, name = stringResource(Res.string.invite_uses_label))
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
                onClick = onGenerate
            )
        } else {
            val link = remember(invitation.code) { ApiConfig.default().baseUrl + ApiRoutes.invitePage(invitation.code) }
            val sharer = rememberTextSharer()
            val message = stringResource(Res.string.invite_text, state.group?.name.orEmpty(), link)
            QrImage(text = link, description = stringResource(Res.string.invite_qr))
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer {
                    Text(
                        text = invitation.code,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                CopyCodeButton(code = invitation.code)
            }
            Text(
                text = (invitation.maxUses - invitation.uses).let { pluralStringResource(Res.plurals.invite_until, it, it, formatMillisWithTime(invitation.expiresAt)) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
            TextButtonBox(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.invite_share),
                onClick = { sharer.share(message) }
            )
            TextButton(onClick = onChooseUses) { Text(stringResource(Res.string.invite_change_uses), textAlign = TextAlign.Center) }
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.invite_close)) }
    }
}
