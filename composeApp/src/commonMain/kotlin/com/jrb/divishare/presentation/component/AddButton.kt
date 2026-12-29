package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens

/** What a list has to leave free at its end, so the last of it can be read above the button. */
val AddButtonRoom = 96.dp

/** What is done the most in a screen, always within reach. While the list goes down it only shows the plus, to cover less. */
@Composable
fun AddButton(text: String, isExpanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = isExpanded,
        // The library leaves the text out for whoever listens to the screen
        icon = { Icon(Icons.Default.Add, contentDescription = text) },
        text = { Text(text, fontWeight = FontWeight.Bold) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.padding(bottom = LocalBottomBarInset.current + DiviShareDimens.SpacingMedium)
    )
}
