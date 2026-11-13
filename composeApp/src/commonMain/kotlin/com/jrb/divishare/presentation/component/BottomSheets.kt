package com.jrb.divishare.presentation.screens.newproject

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.component.ContactRow
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddManualParticipantSheet(
    manualName: String,
    onNameChange: (String) -> Unit,
    onAddClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(Res.string.add_participant_title),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            NameTextField(
                modifier = Modifier.fillMaxWidth(),
                value = manualName,
                onValueChange = onNameChange,
                placeholder = stringResource(Res.string.name_placeholder)
            )
            Spacer(modifier = Modifier.height(24.dp))
            TextButtonBox(
                modifier = Modifier.align(Alignment.CenterHorizontally).width(160.dp),
                text = stringResource(Res.string.add_btn),
                enabled = manualName.isNotBlank(),
                onClick = onAddClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFromContactsSheet(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isSyncingContacts: Boolean,
    onSyncContactsClick: () -> Unit,
    availableContacts: List<SelectableProfile>,
    onContactToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.8f)
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = stringResource(Res.string.select_contacts_title),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Sync Contact Button
            Button(
                onClick = onSyncContactsClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp),
                enabled = !isSyncingContacts
            ) {
                if (isSyncingContacts) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.sync_contacts_btn))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(Res.string.search_contacts_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableContacts.filter { it.profile.name.contains(searchQuery, ignoreCase = true) }) { item ->
                    ContactRow(item) { onContactToggle(item.profile.id) }
                }
            }

            // Añadimos un pequeño margen final para que la lista no quede pegada al borde inferior al hacer scroll
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// =========================================================================
// PREVIEWS
// =========================================================================

@Preview(name = "Manual Add Sheet")
@Composable
fun PreviewAddManualParticipantSheet() {
    DiviShareTheme {
        // En preview forzamos a que se renderice como si estuviera abierto
        AddManualParticipantSheet(
            manualName = "Carlos",
            onNameChange = {},
            onAddClick = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Contacts Sheet")
@Composable
fun PreviewAddFromContactsSheet() {
    DiviShareTheme {
        AddFromContactsSheet(
            searchQuery = "",
            onSearchQueryChange = {},
            isSyncingContacts = false,
            onSyncContactsClick = {},
            availableContacts = listOf(
                SelectableProfile(Profile(id = "1", name = "Bea Sánchez"), isSelected = true),
                SelectableProfile(Profile(id = "2", name = "Marie Leclerc"), isSelected = false)
            ),
            onContactToggle = {},
            onDismiss = {}
        )
    }
}