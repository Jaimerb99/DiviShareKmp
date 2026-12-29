package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.SettlementMethod
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.domain.model.memberBalanceDetail
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.component.ApproximateAmount
import com.jrb.divishare.presentation.component.BigAmount
import com.jrb.divishare.presentation.component.ButtonShape
import com.jrb.divishare.presentation.component.DialogCard
import com.jrb.divishare.presentation.component.InfoRow
import com.jrb.divishare.presentation.component.NameAndAmount
import com.jrb.divishare.presentation.component.NumberField
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.isolated
import com.jrb.divishare.utils.thumbnailUrl
import com.jrb.divishare.utils.toCentsOrNull
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.accept
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.debt_detail_balance
import divishare.composeapp.generated.resources.debt_detail_paid
import divishare.composeapp.generated.resources.debt_detail_settled
import divishare.composeapp.generated.resources.debt_detail_share
import divishare.composeapp.generated.resources.former_member
import divishare.composeapp.generated.resources.mark_as_paid
import divishare.composeapp.generated.resources.mark_as_waived
import divishare.composeapp.generated.resources.payment_paid
import divishare.composeapp.generated.resources.payment_waived
import divishare.composeapp.generated.resources.remind_app
import divishare.composeapp.generated.resources.remind_message
import divishare.composeapp.generated.resources.remind_title
import divishare.composeapp.generated.resources.settle_amount
import divishare.composeapp.generated.resources.settle_left
import divishare.composeapp.generated.resources.settle_must_confirm
import divishare.composeapp.generated.resources.settle_paid_question
import divishare.composeapp.generated.resources.settle_too_much
import divishare.composeapp.generated.resources.settle_waived_question
import divishare.composeapp.generated.resources.settlement_undo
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
            val amount = formatMoney(transfer.amountCents, currency)
            NameAndAmount(
                amount = amount,
                modifier = Modifier.weight(1f),
                name = {
                    Text(
                        text = stringResource(Res.string.transfer_pays, from?.displayName.orEmpty().isolated(), to?.displayName.orEmpty().isolated()),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        // Who is paid comes at the end, and it is what matters
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                value = {
                    Text(text = amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    approximate?.let { ApproximateAmount(it) }
                }
            )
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
    canRemind: Boolean,
    isReminding: Boolean,
    onRemind: () -> Unit,
    onSendMessage: () -> Unit,
    onMarkPaid: () -> Unit,
    onWaive: () -> Unit,
    onDismiss: () -> Unit
) {
    BrowserBackCloses(onDismiss)
    // Open whole: half way, the buttons would be out of sight
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = DiviShareDimens.ScreenPadding, end = DiviShareDimens.ScreenPadding, bottom = DiviShareDimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            Text(
                text = stringResource(Res.string.transfer_pays, from?.displayName.orEmpty().isolated(), to?.displayName.orEmpty().isolated()),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Column {
                BigAmount(formatMoney(transfer.amountCents, currency), MaterialTheme.typography.headlineMedium, MaterialTheme.colorScheme.primary)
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

            if (canRemind) {
                Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                    Text(stringResource(Res.string.remind_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                        // Whoever has no account cannot be told in the app
                        if (from?.isGhost == false) {
                            FilledTonalButton(shape = ButtonShape, onClick = onRemind, enabled = !isReminding, modifier = Modifier.weight(1f)) {
                                Text(stringResource(Res.string.remind_app), textAlign = TextAlign.Center)
                            }
                        }
                        FilledTonalButton(shape = ButtonShape, onClick = onSendMessage, modifier = Modifier.weight(1f)) {
                            Text(stringResource(Res.string.remind_message), textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            if (canMarkPaid || canWaive) {
                Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                    if (canMarkPaid) {
                        TextButtonBox(
                            modifier = Modifier.weight(1f),
                            text = stringResource(Res.string.mark_as_paid),
                            onClick = onMarkPaid
                        )
                    }
                    if (canWaive) {
                        // Quieter than the other one: it is the one that gives money up
                        FilledTonalButton(onClick = onWaive, shape = ButtonShape, modifier = Modifier.weight(1f).heightIn(min = DiviShareDimens.ButtonHeight)) {
                            Text(stringResource(Res.string.mark_as_waived), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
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
            InfoRow(stringResource(Res.string.debt_detail_paid), formatMoney(detail.paidCents, currency))
            InfoRow(stringResource(Res.string.debt_detail_share), formatMoney(detail.shareCents, currency))
            // Only when payments between members have moved this balance
            if (detail.settledCents != 0L) {
                InfoRow(stringResource(Res.string.debt_detail_settled), formatMoney(detail.settledCents, currency))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InfoRow(
                label = stringResource(Res.string.debt_detail_balance),
                value = formatMoney(detail.balanceCents, currency),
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

/** A payment that was registered, and the way to take it back when it was a mistake. */
@Composable
fun PaymentRow(
    settlement: Settlement,
    from: GroupMember?,
    to: GroupMember?,
    currency: String,
    // Null for whoever could not register it
    onUndo: (() -> Unit)?
) {
    val former = stringResource(Res.string.former_member)
    val sentence = if (settlement.method == SettlementMethod.WAIVED) Res.string.payment_waived else Res.string.payment_paid
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(start = DiviShareDimens.SpacingMedium, end = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = DiviShareDimens.SpacingSmall)) {
                Text(
                    text = stringResource(sentence, (from?.displayName ?: former).isolated(), (to?.displayName ?: former).isolated()),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(formatMillisDateOnly(settlement.createdAt, withYear = false), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = formatMoney(settlement.amountCents, currency),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = if (onUndo == null) DiviShareDimens.SpacingSmall else 0.dp)
            )
            if (onUndo != null) {
                IconButton(onClick = onUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(Res.string.settlement_undo))
                }
            }
        }
    }
}

/** Asks for the amount that has been paid: all of it, unless something else is written. */
@Composable
fun SettlementDialog(pending: PendingSettlement, from: String, to: String, currency: String, isBusy: Boolean, mustConfirm: Boolean, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissSettlement) }
    val debt = pending.transfer.amountCents
    val cents = pending.cents
    val typed = pending.amount.toCentsOrNull() ?: 0L
    DialogCard(onDismissRequest = close) {
        Text(
            text = stringResource(if (pending.kind == SettlementKind.WAIVED) Res.string.settle_waived_question else Res.string.settle_paid_question, from, to),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.settle_amount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = DiviShareDimens.SpacingMedium, bottom = DiviShareDimens.SpacingSmall)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            NumberField(
                value = pending.amount,
                onValueChange = { onIntent(ProjectUiIntent.SettlementAmountChanged(it)) },
                textStyle = MaterialTheme.typography.headlineMedium,
                name = stringResource(Res.string.settle_amount),
                modifier = Modifier.weight(1f).heightIn(min = 56.dp)
            )
            Text(currencySymbol(currency), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        val note = when {
            typed > debt -> stringResource(Res.string.settle_too_much, formatMoney(debt, currency))
            cents != null && cents < debt -> stringResource(Res.string.settle_left, formatMoney(debt - cents, currency))
            // Better known before than wondering why the debt is still there
            mustConfirm -> stringResource(Res.string.settle_must_confirm, to)
            else -> ""
        }
        Text(
            text = note,
            style = MaterialTheme.typography.bodyMedium,
            color = if (typed > debt) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = DiviShareDimens.SpacingSmall)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall, Alignment.End)) {
            TextButton(onClick = close) { Text(stringResource(Res.string.cancel)) }
            Button(shape = ButtonShape, onClick = { onIntent(ProjectUiIntent.ConfirmSettlement) }, enabled = cents != null && !isBusy) { Text(stringResource(Res.string.accept), fontWeight = FontWeight.Bold) }
        }
    }
}
