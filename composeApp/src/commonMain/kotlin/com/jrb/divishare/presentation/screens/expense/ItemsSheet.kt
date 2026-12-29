package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.component.ChoiceChip
import com.jrb.divishare.presentation.component.CloseKeyboardOnBack
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.NumberField
import com.jrb.divishare.presentation.component.SheetTitle
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.fieldName
import com.jrb.divishare.presentation.component.sheetImePadding
import com.jrb.divishare.presentation.component.withLetters
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatMoney
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.amount_label
import divishare.composeapp.generated.resources.items_add
import divishare.composeapp.generated.resources.items_difference
import divishare.composeapp.generated.resources.items_done
import divishare.composeapp.generated.resources.items_everybody
import divishare.composeapp.generated.resources.items_hint
import divishare.composeapp.generated.resources.items_missing_amount
import divishare.composeapp.generated.resources.items_missing_people
import divishare.composeapp.generated.resources.items_name
import divishare.composeapp.generated.resources.items_remove
import divishare.composeapp.generated.resources.items_sum
import divishare.composeapp.generated.resources.items_title
import divishare.composeapp.generated.resources.items_use_sum
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

/** The products of the ticket and who took each one: from them comes what falls to everybody. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItemsSheet(state: ExpenseUiState, drafts: List<ItemDraft>, onIntent: (ExpenseUiIntent) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val people = state.participants.map { it.member }.filter { member -> !member.hasLeft || drafts.any { member.id in it.memberIds } }
    val written = drafts.filter { !it.isEmpty }
    val sum = written.sumOf { it.cents }
    val difference = state.totalCents - sum
    val unnamed = stringResource(Res.string.items_name)
    // Whoever has already typed a total decides whether it stays
    var useSum by remember { mutableStateOf(false) }
    val close = { onIntent(ExpenseUiIntent.DismissItems) }

    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        CloseKeyboardOnBack()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetImePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DiviShareDimens.ScreenPadding)
                .padding(bottom = DiviShareDimens.SpacingExtraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            SheetTitle(stringResource(Res.string.items_title))
            Text(
                text = stringResource(Res.string.items_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            drafts.forEachIndexed { index, item ->
                ItemCard(
                    item = item,
                    placeholder = "$unnamed ${index + 1}",
                    symbol = currencySymbol(state.currency),
                    people = people,
                    onChange = { onIntent(ExpenseUiIntent.ItemChanged(it)) },
                    onRemove = { onIntent(ExpenseUiIntent.RemoveItem(item.id)) }
                )
            }
            TextButton(onClick = { onIntent(ExpenseUiIntent.AddItem) }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(stringResource(Res.string.items_add), modifier = Modifier.padding(start = DiviShareDimens.SpacingSmall))
            }
            Text(
                text = stringResource(Res.string.items_sum, formatMoney(sum, state.currency)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (sum > 0 && state.totalCents > 0 && difference != 0L) {
                Text(
                    text = stringResource(Res.string.items_difference, formatMoney(state.totalCents, state.currency), formatMoney(abs(difference), state.currency)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                ChoiceChip(stringResource(Res.string.items_use_sum, formatMoney(sum, state.currency)), selected = useSum, onClick = { useSum = !useSum })
            }
            TextButtonBox(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.items_done),
                enabled = written.all { it.isComplete },
                onClick = { onIntent(ExpenseUiIntent.ConfirmItems(unnamed, useSum)) }
            )
        }
    }
}

@Composable
private fun ItemCard(
    item: ItemDraft,
    placeholder: String,
    symbol: String,
    people: List<GroupMember>,
    onChange: (ItemDraft) -> Unit,
    onRemove: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val everybody = people.map { it.id }.toSet()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
            .padding(DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            NameTextField(
                modifier = Modifier.weight(1f).fieldName(placeholder),
                value = item.name,
                onValueChange = { onChange(item.copy(name = it)) },
                placeholder = placeholder
            )
            NumberField(
                value = item.amount,
                onValueChange = { onChange(item.copy(amount = it)) },
                textStyle = MaterialTheme.typography.bodyLarge,
                name = "$placeholder, ${stringResource(Res.string.amount_label)}",
                modifier = Modifier.width(76.dp.withLetters).heightIn(min = 40.dp)
            )
            Text(symbol, style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onRemove) { Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.items_remove, placeholder)) }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            val hasEverybody = item.memberIds.containsAll(everybody)
            ChoiceChip(
                text = stringResource(Res.string.items_everybody),
                selected = hasEverybody,
                onClick = { onChange(item.copy(memberIds = if (hasEverybody) emptySet() else everybody)) }
            )
            people.forEach { member ->
                val isIn = member.id in item.memberIds
                ChoiceChip(
                    text = member.displayName,
                    selected = isIn && !hasEverybody,
                    onClick = {
                        // From everybody, touching somebody leaves only that person
                        onChange(item.copy(memberIds = if (hasEverybody && people.size > 1) setOf(member.id) else if (isIn) item.memberIds - member.id else item.memberIds + member.id))
                    }
                )
            }
        }
        val missing = when {
            item.isEmpty || item.isComplete -> null
            item.cents <= 0 -> Res.string.items_missing_amount
            else -> Res.string.items_missing_people
        }
        if (missing != null) Text(stringResource(missing), style = MaterialTheme.typography.bodySmall, color = scheme.error)
    }
}
