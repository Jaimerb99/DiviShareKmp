package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.SettledAccount
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.shareOf
import com.jrb.divishare.domain.model.shownCategory
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.component.BigAmount
import com.jrb.divishare.presentation.component.ButtonShape
import com.jrb.divishare.presentation.component.ExpenseItem
import com.jrb.divishare.presentation.component.NameAndAmount
import com.jrb.divishare.presentation.component.TwoButtons
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.isolated
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.account_expenses
import divishare.composeapp.generated.resources.account_paid_on
import divishare.composeapp.generated.resources.account_sheet_hint
import divishare.composeapp.generated.resources.expense_paid_by_many_on
import divishare.composeapp.generated.resources.expense_paid_by_on
import divishare.composeapp.generated.resources.former_member
import divishare.composeapp.generated.resources.not_your_expense
import divishare.composeapp.generated.resources.pending_confirm
import divishare.composeapp.generated.resources.pending_mine
import divishare.composeapp.generated.resources.pending_refuse
import divishare.composeapp.generated.resources.pending_to_other
import divishare.composeapp.generated.resources.pending_to_you
import divishare.composeapp.generated.resources.pending_withdraw
import divishare.composeapp.generated.resources.section_expenses
import divishare.composeapp.generated.resources.section_payments
import divishare.composeapp.generated.resources.your_share_of
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val AccountIconSize = 24.dp

/** A payment that does not count yet: whoever is paid says whether the money has arrived, and the others see what it is waiting for. */
@Composable
fun PendingPaymentCard(payment: Settlement, state: ProjectUiState, group: Group, onIntent: (ProjectUiIntent) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val names = group.members.associate { it.id to it.displayName }
    val payer = (names[payment.payerId] ?: stringResource(Res.string.former_member)).isolated()
    val receiver = (names[payment.receiverId] ?: stringResource(Res.string.former_member)).isolated()
    val canAnswer = state.canConfirm(payment)
    val isMine = payment.receiverId == state.ownMemberId
    val amount = formatMoney(payment.amountCents, group.currency)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = if (canAnswer) scheme.secondaryContainer else scheme.surfaceVariant,
        contentColor = if (canAnswer) scheme.onSecondaryContainer else scheme.onSurfaceVariant
    ) {
        Column(modifier = Modifier.padding(DiviShareDimens.SpacingMedium), verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(AccountIconSize))
                NameAndAmount(
                    amount = amount,
                    modifier = Modifier.weight(1f),
                    name = {
                        Text(
                            text = when {
                                isMine -> stringResource(Res.string.pending_to_you, payer)
                                payment.payerId == state.ownMemberId -> stringResource(Res.string.pending_mine, receiver)
                                else -> stringResource(Res.string.pending_to_other, payer, receiver)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(formatMillisDateOnly(payment.createdAt, withYear = false), style = MaterialTheme.typography.bodySmall)
                    },
                    value = { Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                )
            }
            if (canAnswer) {
                TwoButtons(
                    first = { room ->
                        OutlinedButton(
                            shape = ButtonShape,
                            onClick = { onIntent(ProjectUiIntent.ClickUndoSettlement(payment)) },
                            // The usual outline is hardly seen on this background
                            border = BorderStroke(1.dp, scheme.onSecondaryContainer),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onSecondaryContainer),
                            modifier = room.heightIn(min = DiviShareDimens.ButtonHeight)
                        ) { Text(stringResource(Res.string.pending_refuse), textAlign = TextAlign.Center) }
                    },
                    second = { room ->
                        Button(
                            shape = ButtonShape,
                            onClick = { onIntent(ProjectUiIntent.ConfirmPayment(payment)) },
                            enabled = state.confirmingId == null,
                            modifier = room.heightIn(min = DiviShareDimens.ButtonHeight)
                        ) { Text(stringResource(Res.string.pending_confirm), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
                    }
                )
            } else if (state.canUndo(payment)) {
                TextButton(onClick = { onIntent(ProjectUiIntent.ClickUndoSettlement(payment)) }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(Res.string.pending_withdraw))
                }
            }
        }
    }
}

/** What is finished, in one line: when it was paid, how much it was and among whom. */
@Composable
fun SettledAccountRow(account: SettledAccount, group: Group, onClick: () -> Unit) {
    val names = group.members.filter { it.id in account.memberIds }.joinToString(", ") { it.displayName }
    val amount = formatMoney(account.spentCents, group.currency)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            Icon(Icons.Default.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(AccountIconSize))
            NameAndAmount(
                amount = amount,
                modifier = Modifier.weight(1f),
                name = {
                    Text(
                        stringResource(Res.string.account_paid_on, formatMillisDateOnly(account.closedAt)),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${pluralStringResource(Res.plurals.account_expenses, account.expenses.size, account.expenses.size)} · ${names.isolated()}",
                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                },
                value = { Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            )
        }
    }
}

/** Everything of a finished account, to look at it: its expenses are not changed any more. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettledAccountSheet(account: SettledAccount, group: Group, state: ProjectUiState, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissAccount) }
    val membersById = group.members.associateBy { it.id }
    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DiviShareDimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            item {
                Column {
                    Text(
                        stringResource(Res.string.account_paid_on, formatMillisDateOnly(account.closedAt)),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                    BigAmount(formatMoney(account.spentCents, group.currency), MaterialTheme.typography.headlineMedium, MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.account_sheet_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (account.expenses.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.section_expenses)) }
                items(account.expenses, key = { it.id }) { ExpenseRow(it, state, membersById, group.currency) { onIntent(ProjectUiIntent.ClickExpense(it.id)) } }
            }
            item { SectionHeader(stringResource(Res.string.section_payments)) }
            items(account.payments, key = { it.id }) { payment ->
                PaymentRow(
                    settlement = payment,
                    from = membersById[payment.payerId],
                    to = membersById[payment.receiverId],
                    currency = group.currency,
                    onUndo = if (state.canUndo(payment)) {
                        { onIntent(ProjectUiIntent.ClickUndoSettlement(payment)) }
                    } else null
                )
            }
            item { Text("", modifier = Modifier.padding(bottom = DiviShareDimens.SpacingSmall)) }
        }
    }
}

/** An expense of the list, with what falls to whoever looks at it. */
@Composable
fun ExpenseRow(expense: Expense, state: ProjectUiState, membersById: Map<String, GroupMember>, currency: String, onClick: () -> Unit) {
    val share = expense.shareOf(state.ownMemberId)
    ExpenseItem(
        expenseName = expense.description,
        category = expense.shownCategory.icon,
        amount = formatMoney(expense.amountCents, currency),
        detail = stringResource(
            if (expense.payers.isEmpty()) Res.string.expense_paid_by_on else Res.string.expense_paid_by_many_on,
            expense.paidCents.keys.map { membersById[it]?.displayName ?: stringResource(Res.string.former_member) }.joinToString(", ").isolated(),
            formatMillisDateOnly(expense.createdAt, withYear = false)
        ),
        share = when {
            state.ownMemberId == null -> null
            share > 0 -> stringResource(Res.string.your_share_of, formatMoney(share, currency))
            else -> stringResource(Res.string.not_your_expense)
        },
        onClick = onClick,
        syncState = expense.syncState
    )
}
