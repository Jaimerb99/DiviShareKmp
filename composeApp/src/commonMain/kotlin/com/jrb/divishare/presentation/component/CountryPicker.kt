package com.jrb.divishare.presentation.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.AllCountries
import com.jrb.divishare.domain.model.Country
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.platform.countryDisplayName
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.search_country_placeholder
import org.jetbrains.compose.resources.stringResource

private val SheetMaxHeight = 520.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryPickerSheet(
    onSelect: (Country) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    // Names are in the language of the device, so the list is built and sorted once per opening
    val countries = remember { AllCountries.map { it to countryDisplayName(it.isoCode) }.sortedBy { it.second } }
    val visible = countries.filter { (country, name) ->
        query.isBlank() || name.contains(query.trim(), ignoreCase = true) || country.dialPrefix.contains(query.trim())
    }

    BrowserBackCloses(onDismiss)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(Res.string.search_country_placeholder)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DiviShareDimens.ScreenPadding)
                .fieldName(stringResource(Res.string.search_country_placeholder))
        )
        LazyColumn(modifier = Modifier.heightIn(max = SheetMaxHeight)) {
            items(visible, key = { it.first.isoCode }) { (country, name) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(country) }
                        .padding(horizontal = DiviShareDimens.ScreenPadding, vertical = DiviShareDimens.SpacingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
                ) {
                    FlagIcon(isoCode = country.isoCode)
                    Text(text = name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(
                        text = country.dialPrefix,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
