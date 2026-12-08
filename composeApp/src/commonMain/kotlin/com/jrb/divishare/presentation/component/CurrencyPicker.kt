package com.jrb.divishare.presentation.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.currencyFlagIso
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.currency_search_placeholder
import org.jetbrains.compose.resources.stringResource

private val SheetMaxHeight = 520.dp
private val FlagColumnWidth = 40.dp

/** The code of a currency as a button that opens the picker. */
@Composable
fun CurrencyChip(
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(start = DiviShareDimens.SpacingMedium, end = DiviShareDimens.SpacingSmall, top = DiviShareDimens.SpacingSmall, bottom = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            currencyFlagIso(currency)?.let {
                FlagIcon(isoCode = it)
                Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
            }
            Text(text = currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    currencies: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val visible = currencies.filter { query.isBlank() || it.contains(query.trim(), ignoreCase = true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(Res.string.currency_search_placeholder)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DiviShareDimens.ScreenPadding)
        )
        LazyColumn(modifier = Modifier.heightIn(max = SheetMaxHeight)) {
            items(visible, key = { it }) { currency ->
                val isSelected = currency == selected
                val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(currency) }
                        .padding(horizontal = DiviShareDimens.ScreenPadding, vertical = DiviShareDimens.SpacingMedium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Fixed width, so the codes line up even when a currency has no flag
                    Box(modifier = Modifier.width(FlagColumnWidth), contentAlignment = Alignment.CenterStart) {
                        currencyFlagIso(currency)?.let { FlagIcon(isoCode = it) }
                    }
                    Text(
                        text = currency,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = color
                    )
                }
            }
        }
    }
}
