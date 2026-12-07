package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.domain.model.memberBalanceDetail
import com.jrb.divishare.presentation.component.ApproximateAmount
import com.jrb.divishare.presentation.component.InfoRow
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.debt_detail_balance
import divishare.composeapp.generated.resources.debt_detail_paid
import divishare.composeapp.generated.resources.debt_detail_settled
import divishare.composeapp.generated.resources.debt_detail_share
import divishare.composeapp.generated.resources.mark_as_paid
import divishare.composeapp.generated.resources.mark_as_waived
import divishare.composeapp.generated.resources.transfer_pays
import org.jetbrains.compose.resources.stringResource

private val DebtAvatarSize = 36.dp
private val DetailAvatarSize = 32.dp

/** Who pays whom and how much, in one line; tapping it opens the detail with the balances behind it. */
@Composable
fun DebtRow(
    transfer: Transfer,
    from: GroupMember?,
    to: GroupMember?,
    currency: String,
    approximate: String?,
    onClick: () -> Unit
) {
    // Surface with onClick clips its ripple to the shape
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            from?.let { MemberAvatar(it, DebtAvatarSize) }
            Text(
                text = stringResource(Res.string.transfer_pays, from?.displayName.orEmpty(), to?.displayName.orEmpty()),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${transfer.amountCents.formatCents()} $currency",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                approximate?.let { ApproximateAmount(it) }
            }
        }
    }
}

/** The debt in full: the balance of each of the two people and where it comes from, and the ways to settle it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailSheet(
    transfer: Transfer,
    from: GroupMember?,
    to: GroupMember?,
    expenses: List<Expense>,
    balances: Map<String, Long>,
    currency: String,
    approximate: String?,
    canMarkPaid: Boolean,
    canWaive: Boolean,
    onMarkPaid: () -> Unit,
    onWaive: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = DiviShareDimens.ScreenPadding, end = DiviShareDimens.ScreenPadding, bottom = DiviShareDimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            Text(
                text = stringResource(Res.string.transfer_pays, from?.displayName.orEmpty(), to?.displayName.orEmpty()),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Column {
                Text(
                    text = "${transfer.amountCents.formatCents()} $currency",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                approximate?.let { ApproximateAmount(it) }
            }

            listOfNotNull(from, to).forEach { member ->
                MemberBalanceBlock(
                    member = member,
                    expenses = expenses,
                    balanceCents = balances[member.id] ?: 0L,
                    currency = currency
                )
            }

            if (canMarkPaid || canWaive) {
                Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                    if (canMarkPaid) {
                        TextButtonBox(
                            modifier = Modifier.weight(1f),
                            text = stringResource(Res.string.mark_as_paid),
                            fontSize = 14,
                            onClick = onMarkPaid
                        )
                    }
                    if (canWaive) {
                        TextButtonBox(
                            modifier = Modifier.weight(1f),
                            text = stringResource(Res.string.mark_as_waived),
                            fontSize = 14,
                            onClick = onWaive
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberBalanceBlock(member: GroupMember, expenses: List<Expense>, balanceCents: Long, currency: String) {
    val detail = memberBalanceDetail(member.id, expenses, balanceCents)
    val colors = DiviShareTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                MemberAvatar(member, DetailAvatarSize)
                Text(text = member.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            }
            InfoRow(stringResource(Res.string.debt_detail_paid), money(detail.paidCents, currency))
            InfoRow(stringResource(Res.string.debt_detail_share), money(detail.shareCents, currency))
            // Only when payments between members have moved this balance
            if (detail.settledCents != 0L) {
                InfoRow(stringResource(Res.string.debt_detail_settled), money(detail.settledCents, currency))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InfoRow(
                label = stringResource(Res.string.debt_detail_balance),
                value = money(detail.balanceCents, currency),
                valueColor = when {
                    detail.balanceCents > 0 -> colors.positiveBalance
                    detail.balanceCents < 0 -> colors.negativeBalance
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun MemberAvatar(member: GroupMember, size: androidx.compose.ui.unit.Dp) {
    ProfileAvatar(
        name = member.displayName,
        colorKey = member.avatarKey,
        size = size,
        photo = member.avatarUrl?.let { thumbnailUrl(it, PROJECT_AVATAR_THUMBNAIL_PX) },
        modifier = Modifier.size(size)
    )
}

private fun money(cents: Long, currency: String): String = "${cents.formatCents()} $currency"
