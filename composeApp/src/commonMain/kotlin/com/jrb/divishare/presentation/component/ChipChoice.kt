package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens

/** One of a few things, in a row that moves by itself to the one that is chosen. */
@Composable
fun <T> ChipChoice(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    title: String? = null,
    icon: ((T) -> ImageVector?)? = null,
    // The margin of the screen: the row goes over it, so it is seen that there is more
    bleed: Dp = 0.dp
) {
    val listState = rememberLazyListState()
    // In the browser the texts arrive after the row: until it is measured with them, everything seems to be in sight
    val isWritten = options.map { label(it) }.all { it.isNotEmpty() }
    LaunchedEffect(selected, isWritten) {
        val index = options.indexOf(selected)
        repeat(2) { withFrameNanos { } }
        val isInSight = listState.layoutInfo.visibleItemsInfo.any { it.index == index && it.offset >= 0 && it.offset + it.size <= listState.layoutInfo.viewportEndOffset }
        if (index >= 0 && !isInSight) listState.animateScrollToItem(index)
    }
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        if (title != null) {
            FieldLabel(title)
        }
        LazyRow(state = listState, modifier = Modifier.bleedHorizontally(bleed), contentPadding = PaddingValues(horizontal = bleed), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            items(options) { option ->
                val image = icon?.invoke(option)
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                    // The colours of the theme, as in ChoiceChip: the grey ones of the library were hardly seen in the dark
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = option == selected,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        selectedBorderWidth = 1.dp
                    ),
                    leadingIcon = if (image == null) null else {
                        { Icon(image, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                    }
                )
            }
        }
    }
}
