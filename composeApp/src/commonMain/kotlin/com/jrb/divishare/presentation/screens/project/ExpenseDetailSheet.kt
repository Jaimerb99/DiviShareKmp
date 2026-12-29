package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jrb.divishare.domain.model.ActivityAction
import com.jrb.divishare.domain.model.ActivityEntity
import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.shownCategory
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.component.BigAmount
import com.jrb.divishare.presentation.component.ButtonShape
import com.jrb.divishare.presentation.component.NameAndAmount
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.model.label
import com.jrb.divishare.presentation.screens.activity.inWords
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMillisWithTime
import com.jrb.divishare.utils.formatMoney
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_unknown_actor
import divishare.composeapp.generated.resources.delete_expense
import divishare.composeapp.generated.resources.detail_items
import divishare.composeapp.generated.resources.detail_paid_by
import divishare.composeapp.generated.resources.detail_shares
import divishare.composeapp.generated.resources.detail_story
import divishare.composeapp.generated.resources.detail_you
import divishare.composeapp.generated.resources.edit_expense
import divishare.composeapp.generated.resources.expense_closed_on
import divishare.composeapp.generated.resources.expense_receipt_title
import divishare.composeapp.generated.resources.former_member
import divishare.composeapp.generated.resources.story_create
import divishare.composeapp.generated.resources.story_delete
import divishare.composeapp.generated.resources.story_receipt
import divishare.composeapp.generated.resources.story_restore
import divishare.composeapp.generated.resources.story_update
import org.jetbrains.compose.resources.stringResource

private val ReceiptSize = 72.dp

/** Everything about an expense, to look at it without the risk of changing it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailSheet(expense: Expense, group: Group, state: ProjectUiState, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissExpense) }
    val scheme = MaterialTheme.colorScheme
    val names = group.members.associate { it.id to it.displayName }
    val receipt: Any? = state.openReceipt ?: expense.receiptUrl

    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = DiviShareDimens.ScreenPadding)) {
            // The buttons stay in sight however long the rest is
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
                Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(expense.description, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        BigAmount(formatMoney(expense.amountCents, group.currency), MaterialTheme.typography.headlineMedium, scheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                            Icon(expense.shownCategory.icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Text(
                                "${stringResource(expense.shownCategory.label)} · ${formatMillisDateOnly(expense.createdAt)}",
                                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    if (receipt != null) {
                        AsyncImage(
                            model = receipt,
                            contentDescription = stringResource(Res.string.expense_receipt_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(ReceiptSize).clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)).clickable { onIntent(ProjectUiIntent.ClickReceipt) }
                        )
                    }
                }

                DetailTitle(stringResource(Res.string.detail_paid_by))
                expense.paidCents.forEach { (memberId, cents) -> PersonAmount(names[memberId], cents, group.currency, isOwn = memberId == state.ownMemberId) }

                DetailTitle(stringResource(Res.string.detail_shares))
                expense.splits.sortedByDescending { it.owedById == state.ownMemberId }.forEach { split ->
                    PersonAmount(names[split.owedById], split.amountCents, group.currency, isOwn = split.owedById == state.ownMemberId)
                }

                if (expense.items.isNotEmpty()) {
                    DetailTitle(stringResource(Res.string.detail_items))
                    expense.items.forEach { item ->
                        AmountLine(item.name, formatMoney(item.amountCents, group.currency), hint = item.memberIds.map { names[it] ?: stringResource(Res.string.former_member) }.joinToString(", "))
                    }
                }

                state.story.value?.takeIf { it.isNotEmpty() }?.let { story ->
                    DetailTitle(stringResource(Res.string.detail_story))
                    story.forEach { StoryLine(it, group.currency) }
                }
            }
            val closedAt = expense.closedAt
            if (closedAt != null) {
                Text(
                    stringResource(Res.string.expense_closed_on, formatMillisDateOnly(closedAt)),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = DiviShareDimens.SpacingMedium)
                )
            } else Row(
                modifier = Modifier.padding(vertical = DiviShareDimens.SpacingMedium),
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                OutlinedButton(
                    shape = ButtonShape,
                    onClick = { onIntent(ProjectUiIntent.ClickDeleteExpense) },
                    modifier = Modifier.weight(1f).heightIn(min = DiviShareDimens.ButtonHeight),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.error)
                ) { Text(stringResource(Res.string.delete_expense)) }
                Button(shape = ButtonShape, onClick = { onIntent(ProjectUiIntent.EditExpense) }, modifier = Modifier.weight(1f).heightIn(min = DiviShareDimens.ButtonHeight)) {
                    Text(stringResource(Res.string.edit_expense), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DetailTitle(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

@Composable
private fun PersonAmount(name: String?, cents: Long, currency: String, isOwn: Boolean) {
    val shown = name ?: stringResource(Res.string.former_member)
    AmountLine(if (isOwn) stringResource(Res.string.detail_you, shown) else shown, formatMoney(cents, currency), isStrong = isOwn)
}

@Composable
private fun AmountLine(label: String, amount: String, hint: String? = null, isStrong: Boolean = false) {
    val weight = if (isStrong) FontWeight.Bold else FontWeight.Normal
    NameAndAmount(
        amount = amount,
        name = {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = weight)
            hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        value = { Text(amount, style = MaterialTheme.typography.bodyLarge, fontWeight = weight) }
    )
}

@Composable
private fun StoryLine(entry: ActivityEntry, currency: String) {
    val message = when {
        entry.entityType == ActivityEntity.RECEIPT -> Res.string.story_receipt
        entry.action == ActivityAction.CREATE -> Res.string.story_create
        entry.action == ActivityAction.DELETE -> Res.string.story_delete
        entry.action == ActivityAction.RESTORE -> Res.string.story_restore
        else -> Res.string.story_update
    }
    Column {
        Text(stringResource(message, entry.actorName ?: stringResource(Res.string.activity_unknown_actor)), style = MaterialTheme.typography.bodyMedium)
        entry.changes.forEach { change -> change.inWords(currency)?.let { Text(it, style = MaterialTheme.typography.bodySmall) } }
        Text(formatMillisWithTime(entry.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
