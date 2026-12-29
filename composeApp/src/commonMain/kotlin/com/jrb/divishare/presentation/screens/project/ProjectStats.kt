package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.Month
import com.jrb.divishare.domain.model.MonthTotal
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.categoriesOf
import com.jrb.divishare.domain.model.monthTotalsOf
import com.jrb.divishare.domain.model.monthsOf
import com.jrb.divishare.domain.model.paymentTotalsOf
import com.jrb.divishare.domain.model.shownCategory
import com.jrb.divishare.domain.model.spentBy
import com.jrb.divishare.domain.model.statsOf
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.component.BigAmount
import com.jrb.divishare.presentation.component.ChipChoice
import com.jrb.divishare.presentation.component.InfoRow
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.model.label
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.formatMonth
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.detail_you
import divishare.composeapp.generated.resources.former_member
import divishare.composeapp.generated.resources.stats_all
import divishare.composeapp.generated.resources.stats_by_category
import divishare.composeapp.generated.resources.stats_by_month
import divishare.composeapp.generated.resources.stats_by_person
import divishare.composeapp.generated.resources.stats_group
import divishare.composeapp.generated.resources.stats_nothing
import divishare.composeapp.generated.resources.stats_paid
import divishare.composeapp.generated.resources.stats_payments
import divishare.composeapp.generated.resources.stats_received
import divishare.composeapp.generated.resources.stats_sent
import divishare.composeapp.generated.resources.stats_spent
import divishare.composeapp.generated.resources.stats_title
import divishare.composeapp.generated.resources.stats_title_of
import org.jetbrains.compose.resources.stringResource

private val BarHeight = 8.dp
private val ColumnsHeight = 120.dp
private val ColumnMaxWidth = 20.dp
private val ColumnShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
// As many as fit with their names in a phone
private const val MONTHS_SHOWN = 6

/** What the group has spent and who has put the money in, or the same of one person. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(group: Group, expenses: List<Expense>, payments: List<Settlement>, ownMemberId: String?, onDismiss: () -> Unit) {
    var month by remember { mutableStateOf<Month?>(null) }
    // Null is the whole group
    var person by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<ExpenseCategory?>(null) }
    val months = remember(expenses) { monthsOf(expenses) }
    val counted = remember(expenses, month) { if (month == null) expenses else expenses.filter { Month.of(it) == month } }
    val stats = remember(counted) { statsOf(counted) }
    val categories = remember(counted, person) { categoriesOf(counted, person) }
    val monthTotals = remember(expenses, person) { monthTotalsOf(expenses, person, MONTHS_SHOWN) }
    val names = remember(group) { group.members.associate { it.id to it.displayName } }
    val former = stringResource(Res.string.former_member)
    val scheme = MaterialTheme.colorScheme
    fun money(cents: Long) = formatMoney(cents, group.currency)
    val spent = categories.sumOf { it.cents }

    BrowserBackCloses(onDismiss)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = DiviShareDimens.ScreenPadding, end = DiviShareDimens.ScreenPadding, bottom = DiviShareDimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            val everybody = stringResource(Res.string.stats_group)
            val people = listOfNotNull(ownMemberId) + group.members.map { it.id }.filter { it != ownMemberId }
            ChipChoice(
                options = listOf<String?>(null) + people, selected = person, onSelect = { person = it }, bleed = DiviShareDimens.ScreenPadding,
                label = { id -> if (id == null) everybody else (names[id] ?: former).let { if (id == ownMemberId) stringResource(Res.string.detail_you, it) else it } }
            )
            // With only one there is nothing to choose
            if (months.size > 1) {
                val all = stringResource(Res.string.stats_all)
                ChipChoice(
                    options = listOf<Month?>(null) + months, selected = month, onSelect = { month = it }, bleed = DiviShareDimens.ScreenPadding,
                    label = { it?.let(::formatMonth) ?: all }
                )
            }

            Column {
                val of = person?.let { names[it] ?: former }
                Text(if (of == null) stringResource(Res.string.stats_title) else stringResource(Res.string.stats_title_of, of), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                BigAmount(money(spent), MaterialTheme.typography.headlineMedium, scheme.primary)
            }

            // Who puts the money in and who spends it, all on the same scale
            StatsTitle(stringResource(Res.string.stats_by_person))
            val most = stats.members.maxOfOrNull { maxOf(it.paidCents, it.shareCents) } ?: 0L
            stats.members.filter { person == null || it.memberId == person }.forEach { member ->
                Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
                    if (person == null) Text(names[member.memberId] ?: former, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    LabeledBar(stringResource(Res.string.stats_paid), member.paidCents, most, money(member.paidCents), scheme.primary)
                    LabeledBar(stringResource(Res.string.stats_spent), member.shareCents, most, money(member.shareCents), scheme.tertiary)
                }
            }
            if (person != null && stats.members.none { it.memberId == person }) Nothing()

            person?.let { id ->
                val totals = paymentTotalsOf(if (month == null) payments else payments.filter { Month.of(it.createdAt) == month }, id)
                if (totals.sentCents > 0 || totals.receivedCents > 0) {
                    StatsTitle(stringResource(Res.string.stats_payments))
                    InfoRow(stringResource(Res.string.stats_sent), money(totals.sentCents))
                    InfoRow(stringResource(Res.string.stats_received), money(totals.receivedCents))
                }
            }

            if (monthTotals.size > 1) {
                HorizontalDivider(color = scheme.outlineVariant)
                StatsTitle(stringResource(Res.string.stats_by_month))
                MonthColumns(monthTotals, month, isOfPerson = person != null, money = ::money, onSelect = { month = if (month == it) null else it })
            }

            HorizontalDivider(color = scheme.outlineVariant)
            StatsTitle(stringResource(Res.string.stats_by_category))
            if (categories.isEmpty()) Nothing()
            categories.forEach { total ->
                val fraction = if (spent == 0L) 0f else total.cents.toFloat() / spent
                val isOpen = open == total.category
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)).clickable { open = if (isOpen) null else total.category },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
                ) {
                    Icon(total.category.icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(24.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        LabeledBar(stringResource(total.category.label), total.cents, spent, "${money(total.cents)} · ${(fraction * 100 + 0.5f).toInt()} %", scheme.primary)
                    }
                    Icon(if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
                if (isOpen) {
                    Column(modifier = Modifier.padding(start = DiviShareDimens.SpacingExtraLarge)) {
                        counted.filter { it.shownCategory == total.category && it.spentBy(person) > 0 }.sortedByDescending { it.createdAt }.forEach { expense ->
                            InfoRow("${expense.description} · ${formatMillisDateOnly(expense.createdAt, withYear = false)}", money(expense.spentBy(person)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTitle(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

@Composable
private fun Nothing() = Text(stringResource(Res.string.stats_nothing), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** A bar with its name and its figure on top: the colour is never the only thing that tells them apart. */
@Composable
private fun LabeledBar(label: String, cents: Long, most: Long, value: String, color: Color) {
    val fraction = if (most <= 0L) 0f else (cents.toFloat() / most).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
        InfoRow(label, value)
        Box(modifier = Modifier.fillMaxWidth().height(BarHeight).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            // The smallest amount is seen, and nothing is nothing
            if (cents > 0) Box(modifier = Modifier.fillMaxWidth(fraction.coerceAtLeast(0.01f)).height(BarHeight).clip(CircleShape).background(color))
        }
    }
}

/** A column for each month, or two for a person: what they put in and what they spent. Tapping one leaves only that month. */
@Composable
private fun MonthColumns(totals: List<MonthTotal>, selected: Month?, isOfPerson: Boolean, money: (Long) -> String, onSelect: (Month) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val most = totals.maxOf { maxOf(it.paidCents, it.shareCents) }.coerceAtLeast(1L)
    val paid = stringResource(Res.string.stats_paid)
    val spent = stringResource(Res.string.stats_spent)

    if (isOfPerson) {
        Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
            LegendEntry(paid, scheme.primary)
            LegendEntry(spent, scheme.tertiary)
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
        totals.forEach { total ->
            val name = formatMonth(total.month)
            val figures = if (isOfPerson) "$name. $paid ${money(total.paidCents)}. $spent ${money(total.shareCents)}" else "$name. ${money(total.shareCents)}"
            // The ones that are not being looked at stay behind
            val strength = if (selected == null || selected == total.month) 1f else 0.35f
            Column(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)).clickable { onSelect(total.month) }
                    .semantics { contentDescription = figures },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.height(ColumnsHeight).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (isOfPerson) MonthColumn(total.paidCents, most, scheme.primary.copy(alpha = strength), Modifier.weight(1f, fill = false))
                    MonthColumn(total.shareCents, most, (if (isOfPerson) scheme.tertiary else scheme.primary).copy(alpha = strength), Modifier.weight(1f, fill = false))
                }
                HorizontalDivider(color = scheme.outlineVariant)
                Text(
                    name.substringBefore(' ').take(3), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                    fontWeight = if (selected == total.month) FontWeight.Bold else FontWeight.Normal, color = scheme.onSurfaceVariant
                )
            }
        }
    }
    val told = totals.firstOrNull { it.month == selected } ?: totals.last()
    if (isOfPerson) {
        InfoRow("${formatMonth(told.month)} · $paid", money(told.paidCents))
        InfoRow("${formatMonth(told.month)} · $spent", money(told.shareCents))
    } else InfoRow(formatMonth(told.month), money(told.shareCents))
}

@Composable
private fun MonthColumn(cents: Long, most: Long, color: Color, modifier: Modifier) {
    val fraction = if (cents <= 0) 0f else (cents.toFloat() / most).coerceIn(0.02f, 1f)
    Box(modifier = modifier.widthIn(max = ColumnMaxWidth).fillMaxWidth().fillMaxHeight(fraction).background(color, ColumnShape))
}

@Composable
private fun LegendEntry(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
