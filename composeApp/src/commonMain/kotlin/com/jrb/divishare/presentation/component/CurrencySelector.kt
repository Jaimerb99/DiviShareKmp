package com.jrb.divishare.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.CurrenciesNotForExpenses
import com.jrb.divishare.domain.model.currencyBadge
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.platform.currencyName
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.currency_all
import divishare.composeapp.generated.resources.currency_change_desc
import divishare.composeapp.generated.resources.currency_search_by_name
import divishare.composeapp.generated.resources.currency_suggested
import org.jetbrains.compose.resources.stringResource

private val SuggestedCurrencies = listOf("EUR", "USD", "GBP", "CHF")

private val PillHeight = 40.dp
private val BadgeSize = 26.dp
private val PopoverWidth = 340.dp
private val PopoverListMaxHeight = 200.dp
private val PopoverRowHeight = 40.dp
private val SheetRowHeight = 52.dp
private val SuggestionHeight = 64.dp
private val SuggestionBadgeSize = 34.dp
private val CodeColumnWidth = 44.dp
private val POPOVER_MIN_WIDTH = 800.dp
private val POPOVER_MAX_HEIGHT = 500.dp
private const val SHEET_HEIGHT_FRACTION = 0.85f
private const val SELECTED_ALPHA = 0.14f

private data class CurrencyOption(val code: String, val name: String, val badge: String)

private data class CurrencyNote(val text: String, val icon: ImageVector)

// The currencies the server publishes that the device can name: the others would show up as a bare code
@Composable
private fun rememberCurrencyOptions(codes: List<String>): List<CurrencyOption> = remember(codes) {
    codes.filter { it !in CurrenciesNotForExpenses }.mapNotNull { code ->
        currencyName(code)?.let { CurrencyOption(code, it.replaceFirstChar(Char::uppercase), currencyBadge(code)) }
    }
}

private fun String.searchKey() = lowercase().map {
    when (it) {
        'á' -> 'a'
        'é' -> 'e'
        'í' -> 'i'
        'ó' -> 'o'
        'ú', 'ü' -> 'u'
        'ñ' -> 'n'
        else -> it
    }
}.joinToString("")

private fun List<CurrencyOption>.matching(query: String): List<CurrencyOption> {
    val key = query.trim().searchKey()
    if (key.isEmpty()) return this
    return filter { key in it.code.searchKey() || key in it.name.searchKey() || key in it.badge.searchKey() }
}

/**
 * A currency as a pill to put inside a field or a row. It opens a popover under the pill in wide or short windows and
 * a bottom sheet otherwise. [title] heads the sheet and [note] (with [noteIcon]) explains what the choice affects.
 */
@Composable
fun CurrencySelector(
    currency: String,
    currencies: List<String>,
    expanded: Boolean,
    title: String,
    note: String,
    noteIcon: ImageVector,
    onOpen: () -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val options = rememberCurrencyOptions(currencies)
    val window = LocalWindowInfo.current.containerSize
    val asPopover = with(LocalDensity.current) { window.width.toDp() >= POPOVER_MIN_WIDTH || window.height.toDp() < POPOVER_MAX_HEIGHT }
    val footer = CurrencyNote(text = note, icon = noteIcon)
    Box(modifier = modifier) {
        CurrencyPill(currency = currency, expanded = expanded, onClick = onOpen)
        if (expanded) {
            if (asPopover) {
                CurrencyPopover(options, currency, footer, onSelect, onDismiss)
            } else {
                CurrencySheet(options, currency, title, footer, onSelect, onDismiss)
            }
        }
    }
}

@Composable
private fun CurrencyPill(currency: String, expanded: Boolean, onClick: () -> Unit) {
    val description = stringResource(Res.string.currency_change_desc, currency)
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = PillHeight),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CurrencyBadge(badge = currencyBadge(currency), size = BadgeSize)
            Text(text = currency, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Icon(
                imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                contentDescription = description,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CurrencyBadge(badge: String, size: Dp, selected: Boolean = true) {
    Box(
        modifier = Modifier
            .size(size)
            .background(
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = badge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            // The longer badges ("NZ$", a bare code) need less room per letter to stay inside the circle
            fontSize = (size * if (badge.length > 1) 0.36f else 0.5f).asLetters(),
            lineHeight = (size * 0.6f).asLetters(),
            maxLines = 1
        )
    }
}

@Composable
private fun CurrencySearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().fieldName(stringResource(Res.string.currency_search_by_name)),
        singleLine = true,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
        placeholder = { Text(stringResource(Res.string.currency_search_by_name)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun NoteLine(note: CurrencyNote, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            imageVector = note.icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = note.text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CurrencyRow(option: CurrencyOption, selected: Boolean, height: Dp, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = SELECTED_ALPHA) else Color.Transparent,
                shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        Text(
            text = option.code,
            modifier = Modifier.width(CodeColumnWidth),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = option.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(text = option.badge, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun CurrencyPopover(
    options: List<CurrencyOption>,
    selected: String,
    note: CurrencyNote,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val visible = options.matching(query)
    val suggested = SuggestedCurrencies.mapNotNull { code -> options.firstOrNull { it.code == code } }

    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        modifier = Modifier.width(PopoverWidth),
        offset = DpOffset(0.dp, DiviShareDimens.SpacingSmall),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusLarge)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CurrencySearchField(query = query, onQueryChange = { query = it })
            if (query.isBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggested.forEach { option ->
                        SuggestionChip(option = option, selected = option.code == selected, onClick = { onSelect(option.code) })
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Column(modifier = Modifier.heightIn(max = PopoverListMaxHeight).verticalScroll(rememberScrollState())) {
                visible.forEach { option ->
                    CurrencyRow(option, option.code == selected, PopoverRowHeight) { onSelect(option.code) }
                }
            }
            NoteLine(note, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun SuggestionChip(option: CurrencyOption, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = SELECTED_ALPHA) else Color.Transparent,
        border = BorderStroke(
            1.5.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            text = "${option.badge} ${option.code}",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencySheet(
    options: List<CurrencyOption>,
    selected: String,
    title: String,
    note: CurrencyNote,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val visible = options.matching(query)
    val suggested = SuggestedCurrencies.mapNotNull { code -> options.firstOrNull { it.code == code } }

    BrowserBackCloses(onDismiss)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(SHEET_HEIGHT_FRACTION)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                NoteLine(note)
            }
            CurrencySearchField(query = query, onQueryChange = { query = it })

            if (query.isBlank()) {
                SectionLabel(stringResource(Res.string.currency_suggested))
                suggested.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { option ->
                            SuggestionCard(
                                option = option,
                                selected = option.code == selected,
                                onClick = { onSelect(option.code) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
                SectionLabel(stringResource(Res.string.currency_all))
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(visible, key = { it.code }) { option ->
                    CurrencyRow(option, option.code == selected, SheetRowHeight) { onSelect(option.code) }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SuggestionCard(option: CurrencyOption, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(SuggestionHeight),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius - 2.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = SELECTED_ALPHA) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            if (selected) 2.dp else 1.5.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CurrencyBadge(badge = option.badge, size = SuggestionBadgeSize, selected = selected)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = option.code, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
