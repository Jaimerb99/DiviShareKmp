package com.jrb.divishare.presentation.component

import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.platform.PlatformBackHandler
import com.jrb.divishare.presentation.common.EmailSearch
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.asString
import com.jrb.divishare.presentation.screens.newproject.ContactsStatus
import com.jrb.divishare.presentation.screens.newproject.SelectableContact
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.isValidEmail
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.add_btn
import divishare.composeapp.generated.resources.add_participant_title
import divishare.composeapp.generated.resources.contacts_denied
import divishare.composeapp.generated.resources.contacts_empty_action
import divishare.composeapp.generated.resources.contacts_empty_hint
import divishare.composeapp.generated.resources.contacts_empty_title
import divishare.composeapp.generated.resources.contacts_explanation
import divishare.composeapp.generated.resources.contacts_local_numbers_tip
import divishare.composeapp.generated.resources.contacts_unavailable
import divishare.composeapp.generated.resources.email_search_btn
import divishare.composeapp.generated.resources.email_search_hint
import divishare.composeapp.generated.resources.email_search_not_found
import divishare.composeapp.generated.resources.name_no_parentheses
import divishare.composeapp.generated.resources.name_placeholder
import divishare.composeapp.generated.resources.search_contacts_placeholder
import divishare.composeapp.generated.resources.select_contacts_title
import divishare.composeapp.generated.resources.sync_contacts_btn
import divishare.composeapp.generated.resources.add_from_contacts_btn
import divishare.composeapp.generated.resources.add_manually_btn
import divishare.composeapp.generated.resources.ic_add_contact
import divishare.composeapp.generated.resources.ic_contacts
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val FOUND_AVATAR_PX = 96

/** The first back gesture closes the keyboard and only the next one closes the sheet. */
@Composable
internal fun CloseKeyboardOnBack() {
    val density = LocalDensity.current
    val keyboardVisible = WindowInsets.ime.getBottom(density) > 0 || LocalRootImeHeight.current > 0.dp
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    PlatformBackHandler(enabled = keyboardVisible) {
        keyboard?.hide()
        focusManager.clearFocus()
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemberOptionsSheet(
    onAddByName: () -> Unit,
    onAddFromContacts: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(horizontal = DiviShareDimens.ScreenPadding).padding(bottom = DiviShareDimens.SpacingExtraLarge)) {
            SheetTitle(stringResource(Res.string.add_participant_title))
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
            // The same buttons as when the group is created
            Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
                ParticipantActionBox(
                    label = stringResource(Res.string.add_manually_btn),
                    icon = Res.drawable.ic_add_contact,
                    modifier = Modifier.weight(1f),
                    onClick = onAddByName
                )
                ParticipantActionBox(
                    label = stringResource(Res.string.add_from_contacts_btn),
                    icon = Res.drawable.ic_contacts,
                    modifier = Modifier.weight(1f),
                    onClick = onAddFromContacts
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddManualParticipantSheet(
    manualName: String,
    isNameInvalid: Boolean,
    onNameChange: (String) -> Unit,
    email: String,
    emailSearch: EmailSearch,
    onEmailChange: (String) -> Unit,
    onSearchEmail: () -> Unit,
    onAddClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val found = (emailSearch as? EmailSearch.Found)?.match

    ModalBottomSheet(onDismissRequest = onDismiss) {
        CloseKeyboardOnBack()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // The sheet grows above the keyboard instead of being covered by it
                .sheetImePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DiviShareDimens.ScreenPadding)
                .padding(bottom = DiviShareDimens.SpacingExtraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            SheetTitle(stringResource(Res.string.add_participant_title))
            // An account found by email is the person who is added, so the name is not needed
            if (found != null) {
                FoundAccount(found)
            } else {
                NameTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = manualName,
                    onValueChange = onNameChange,
                    placeholder = stringResource(Res.string.name_placeholder)
                )
                if (isNameInvalid) {
                    Text(
                        text = stringResource(Res.string.name_no_parentheses),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Text(
                text = stringResource(Res.string.email_search_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                Box(modifier = Modifier.weight(1f)) { EmailTextField(value = email, onValueChange = onEmailChange) }
                FilledTonalIconButton(
                    onClick = onSearchEmail,
                    enabled = isValidEmail(email.trim()) && emailSearch != EmailSearch.Searching
                ) {
                    if (emailSearch == EmailSearch.Searching) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = stringResource(Res.string.email_search_btn))
                    }
                }
            }
            when (emailSearch) {
                is EmailSearch.NotFound -> SheetMessage(stringResource(Res.string.email_search_not_found))
                is EmailSearch.Failed -> SheetMessage(emailSearch.message.asString(), isError = true)
                else -> Unit
            }
            TextButtonBox(
                modifier = Modifier
                    .padding(top = DiviShareDimens.SpacingSmall)
                    .width(160.dp),
                text = stringResource(Res.string.add_btn),
                enabled = found != null || (manualName.isNotBlank() && !isNameInvalid),
                onClick = onAddClick
            )
        }
    }
}

// Nobody from the contacts uses the app: a short reason and the way forward instead of a paragraph
@Composable
private fun NoContactsOnApp(skippedLocalNumbers: Boolean, onAddManually: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = DiviShareDimens.SpacingMedium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        Surface(modifier = Modifier.size(72.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(Res.drawable.ic_contacts),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Text(
            text = stringResource(Res.string.contacts_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.contacts_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(onClick = onAddManually, modifier = Modifier.padding(top = DiviShareDimens.SpacingSmall)) {
            Icon(
                painter = painterResource(Res.drawable.ic_add_contact),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
            Text(stringResource(Res.string.contacts_empty_action))
        }
        if (skippedLocalNumbers) {
            Surface(
                shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(top = DiviShareDimens.SpacingSmall)
            ) {
                Row(
                    modifier = Modifier.padding(DiviShareDimens.SpacingSmall + 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = stringResource(Res.string.contacts_local_numbers_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FoundAccount(match: ContactMatch) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        ProfileAvatar(
            name = match.accountName,
            colorKey = match.userId,
            size = 48.dp,
            photo = match.avatarUrl?.let { thumbnailUrl(it, FOUND_AVATAR_PX) }
        )
        Text(text = match.accountName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SheetMessage(text: String, isError: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFromContactsSheet(
    status: ContactsStatus,
    error: UiText?,
    skippedLocalNumbers: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchContactsClick: () -> Unit,
    availableContacts: List<SelectableContact>,
    onContactToggle: (String) -> Unit,
    onAddManually: () -> Unit,
    onDismiss: () -> Unit
) {
    val filteredContacts = remember(availableContacts, searchQuery) {
        availableContacts.filter {
            it.match.contactName.contains(searchQuery, ignoreCase = true) ||
                it.match.accountName.contains(searchQuery, ignoreCase = true)
        }
    }
    val isLoading = status == ContactsStatus.LOADING

    ModalBottomSheet(onDismissRequest = onDismiss) {
        CloseKeyboardOnBack()
        Column(
            modifier = Modifier
                .fillMaxHeight(0.8f)
                .padding(horizontal = DiviShareDimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            SheetTitle(stringResource(Res.string.select_contacts_title))

            when (status) {
                ContactsStatus.IDLE, ContactsStatus.LOADING -> SheetMessage(stringResource(Res.string.contacts_explanation))
                ContactsStatus.DENIED -> SheetMessage(stringResource(Res.string.contacts_denied), isError = true)
                ContactsStatus.UNAVAILABLE -> SheetMessage(stringResource(Res.string.contacts_unavailable), isError = true)
                ContactsStatus.FAILED -> error?.let { SheetMessage(it.asString(), isError = true) }
                ContactsStatus.LOADED -> Unit
            }

            if (status != ContactsStatus.UNAVAILABLE) {
                FilledTonalButton(
                    onClick = onSearchContactsClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
                        Text(stringResource(Res.string.sync_contacts_btn))
                    val searchField = rememberFieldValue(searchQuery)
                    val focusManager = LocalFocusManager.current
                    }
                }
            }

                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            if (status == ContactsStatus.LOADED) {
                if (availableContacts.isEmpty()) {
                    NoContactsOnApp(skippedLocalNumbers = skippedLocalNumbers, onAddManually = onAddManually)
                } else {
                    OutlinedTextField(
                        value = searchField.value,
                        onValueChange = { searchField.edit(it, onSearchQueryChange) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(Res.string.search_contacts_placeholder)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
                    ) {
                        items(filteredContacts, key = { it.match.userId }) { item ->
                            ContactRow(item) { onContactToggle(item.match.userId) }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
        }
    }
}

@Preview(name = "Manual add sheet")
@Composable
private fun AddManualParticipantSheetPreview() {
    DiviShareTheme {
        AddManualParticipantSheet(
            manualName = "Carlos",
            isNameInvalid = false,
            onNameChange = {},
            email = "",
            emailSearch = EmailSearch.Idle,
            onEmailChange = {},
            onSearchEmail = {},
            onAddClick = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Contacts sheet")
@Composable
private fun AddFromContactsSheetPreview() {
    DiviShareTheme {
        AddFromContactsSheet(
            status = ContactsStatus.LOADED,
            error = null,
            skippedLocalNumbers = true,
            searchQuery = "",
            onSearchQueryChange = {},
            onSearchContactsClick = {},
            availableContacts = listOf(
                SelectableContact(ContactMatch("1", "Beatriz Sánchez", "Bea", null), isSelected = true),
                SelectableContact(ContactMatch("2", "Marie Leclerc", "Marie Leclerc", null), isSelected = false)
            ),
            onContactToggle = {},
            onAddManually = {},
            onDismiss = {}
        )
    }
}
