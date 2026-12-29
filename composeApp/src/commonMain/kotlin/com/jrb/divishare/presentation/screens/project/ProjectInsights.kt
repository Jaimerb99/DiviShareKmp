package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.RecurringExpense
import com.jrb.divishare.presentation.component.ChipChoice
import com.jrb.divishare.presentation.component.fieldName
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.model.label
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMoney
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.recurring_next
import divishare.composeapp.generated.resources.recurring_stop
import divishare.composeapp.generated.resources.search_all
import divishare.composeapp.generated.resources.search_clear
import divishare.composeapp.generated.resources.search_expenses
import org.jetbrains.compose.resources.stringResource

// With fewer than these the whole list is seen at a glance
internal const val SEARCH_FROM = 6

/** A box to look for an expense, and the categories that there are in the group. */
@Composable
fun ExpenseSearch(
    query: String,
    category: ExpenseCategory?,
    categories: List<ExpenseCategory>,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (ExpenseCategory?) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().fieldName(stringResource(Res.string.search_expenses)),
            singleLine = true,
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            placeholder = { Text(stringResource(Res.string.search_expenses)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isEmpty()) null else {
                { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.search_clear)) } }
            }
        )
        if (categories.size > 1) {
            val all = stringResource(Res.string.search_all)
            ChipChoice(
                bleed = DiviShareDimens.ScreenPadding,
                options = listOf<ExpenseCategory?>(null) + categories,
                selected = category,
                onSelect = onCategoryChange,
                label = { it?.let { option -> stringResource(option.label) } ?: all },
                icon = { it?.icon }
            )
        }
    }
}

/** An expense that is added by itself, when it comes next, and the way to stop it. */
@Composable
fun RecurringRow(expense: RecurringExpense, currency: String, onStop: () -> Unit) {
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
            Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f).padding(vertical = DiviShareDimens.SpacingSmall)) {
                Text(expense.description, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(Res.string.recurring_next, stringResource(expense.period.label), formatMillisDateOnly(expense.nextAt, withYear = false)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(formatMoney(expense.amountCents, currency), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            IconButton(onClick = onStop) { Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.recurring_stop)) }
        }
    }
}
