package com.jrb.divishare.presentation.screens.newproject

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.DEFAULT_GROUP_ICON
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.platform.sideSafeArea
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.model.toGroupIcon
import com.jrb.divishare.presentation.screens.joingroup.JoinGroupSheet
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val ICON_TILE_LIGHT_ALPHA = 0.6f
private const val ICON_TILE_DARK_ALPHA = 0.8f

@Composable
fun NewProjectScreen(
    viewModel: NewProjectViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToProject: (String) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val requestContactsPermission = rememberContactsPermissionRequester { granted ->
        viewModel.sendIntent(NewProjectUiIntent.ContactsPermissionResult(granted))
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is NewProjectUiEffect.NavigateBack -> onBack()
                is NewProjectUiEffect.NavigateToProject -> onNavigateToProject(effect.projectId)
                is NewProjectUiEffect.RequestContactsPermission -> requestContactsPermission()
                // showFeedback suspends until dismissed, so it must not block the collector
                is NewProjectUiEffect.ShowError -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NewProjectContent(
            state = state,
            onIntent = viewModel::sendIntent
        )
        if (state.showJoinSheet) {
            JoinGroupSheet(
                onDismiss = { viewModel.sendIntent(NewProjectUiIntent.DismissSheets) },
                onJoined = onNavigateToProject
            )
        }
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectContent(
    state: NewProjectUiState,
    onIntent: (NewProjectUiIntent) -> Unit
) {
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            Box(modifier = Modifier.sideSafeArea()) {
                BackToolbar(
                    title = stringResource(Res.string.new_project_appbar),
                    onBack = { onIntent(NewProjectUiIntent.ClickBack) },
                    respectStatusBar = true
                )
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .sideSafeArea()
        ) {
            val isDesktop = maxWidth >= 800.dp
            val isShort = maxHeight < 500.dp

            // Fixed under the form, or scrolling with it when there is little height
            val actions: @Composable ColumnScope.() -> Unit = {
                TextButtonBox(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(min = 200.dp)
                        .height(48.dp),
                    text = stringResource(Res.string.create_btn),
                    enabled = state.isCreateButtonEnabled && !state.isLoading,
                    onClick = { onIntent(NewProjectUiIntent.ClickCreate) }
                )

                TextButton(
                    onClick = { onIntent(NewProjectUiIntent.ClickJoinWithCode) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(Res.string.have_invitation_code))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isDesktop) {
                            Modifier
                                .widthIn(max = 500.dp)
                                .align(Alignment.TopCenter)
                        } else {
                            Modifier
                        }
                    )
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                ) {
                    Labeled(label = stringResource(Res.string.title_label)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                NameTextField(
                                    value = state.title,
                                    onValueChange = { onIntent(NewProjectUiIntent.TitleChanged(it)) },
                                    placeholder = stringResource(Res.string.project_title_placeholder),
                                    trailingContent = {
                                        CurrencySelector(
                                            currency = state.currency,
                                            currencies = state.currencies,
                                            expanded = state.showCurrencyPicker,
                                            title = stringResource(Res.string.currency_group_title),
                                            note = stringResource(Res.string.currency_locked_note),
                                            noteIcon = Icons.Default.Lock,
                                            onOpen = { onIntent(NewProjectUiIntent.ClickCurrency) },
                                            onSelect = { onIntent(NewProjectUiIntent.CurrencySelected(it)) },
                                            onDismiss = { onIntent(NewProjectUiIntent.DismissSheets) },
                                            // Keeps the pill off the edge of the field
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }
                                )
                            }

                            Surface(
                                onClick = { onIntent(NewProjectUiIntent.ClickIconPicker) },
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                // Over a dark background the 60 % used on a light one looks dull, but the full color glares
                                color = MaterialTheme.colorScheme.primary.copy(
                                    alpha = if (DiviShareTheme.isDark) ICON_TILE_DARK_ALPHA else ICON_TILE_LIGHT_ALPHA
                                ),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(state.projectType.toGroupIcon()),
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = stringResource(Res.string.participants_label),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ParticipantActionBox(
                                label = stringResource(Res.string.add_manually_btn),
                                icon = Res.drawable.ic_add_contact,
                                modifier = Modifier.weight(1f)
                            ) { onIntent(NewProjectUiIntent.ClickAddManually) }

                            ParticipantActionBox(
                                label = stringResource(Res.string.add_from_contacts_btn),
                                icon = Res.drawable.ic_contacts,
                                modifier = Modifier.weight(1f)
                            ) { onIntent(NewProjectUiIntent.ClickAddFromContacts) }
                        }

                        if (state.participants.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 16.dp),
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.6f)
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                state.participants.forEach { profile ->
                                    ParticipantRowWhite(profile) {
                                        onIntent(NewProjectUiIntent.RemoveParticipant(it.id))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (isShort) actions()
                }

                if (!isShort) actions()
            }
        }

        if (state.showIconPicker) {
            IconPickerDialog(
                selectedIconKey = state.projectType,
                onIconSelected = {
                    onIntent(NewProjectUiIntent.TypeChanged(it))
                    onIntent(NewProjectUiIntent.DismissSheets)
                },
                onDismiss = { onIntent(NewProjectUiIntent.DismissSheets) }
            )
        }

        if (state.showManualAddSheet) {
            AddManualParticipantSheet(
                manualName = state.manualName,
                isNameInvalid = state.isManualNameInvalid,
                onNameChange = { onIntent(NewProjectUiIntent.ManualNameChanged(it)) },
                email = state.manualEmail,
                emailSearch = state.emailSearch,
                onEmailChange = { onIntent(NewProjectUiIntent.ManualEmailChanged(it)) },
                onSearchEmail = { onIntent(NewProjectUiIntent.SearchByEmail) },
                onAddClick = { onIntent(NewProjectUiIntent.SubmitManualAdd) },
                onDismiss = { onIntent(NewProjectUiIntent.DismissSheets) }
            )
        }

        if (state.showContactsSheet) {
            AddFromContactsSheet(
                status = state.contactsStatus,
                error = state.contactsError,
                skippedLocalNumbers = state.skippedLocalNumbers,
                searchQuery = state.searchQuery,
                onSearchQueryChange = { onIntent(NewProjectUiIntent.SearchQueryChanged(it)) },
                onSearchContactsClick = { onIntent(NewProjectUiIntent.ClickSyncContacts) },
                availableContacts = state.availableContacts,
                onContactToggle = { onIntent(NewProjectUiIntent.ToggleContactSelection(it)) },
                onAddManually = {
                    onIntent(NewProjectUiIntent.DismissSheets)
                    onIntent(NewProjectUiIntent.ClickAddManually)
                },
                onDismiss = { onIntent(NewProjectUiIntent.DismissSheets) }
            )
        }
    }
}

// =========================================================================
// PREVIEWS
// =========================================================================

@Preview(name = "Mobile - With Participants", showBackground = true)
@Composable
fun NewProjectPreview() {
    DiviShareTheme {
        NewProjectContent(
            state = NewProjectUiState(
                title = "Weekend Trip",
                projectType = "airplane",
                participants = listOf(
                    Profile("1", "Madison Smith"),
                    Profile("2", "Pedro Rodríguez")
                ),
                isCreateButtonEnabled = true
            ),
            onIntent = {}
        )
    }
}

@Preview(name = "Mobile - Empty Participants", showBackground = true)
@Composable
fun NewProjectEmptyPreview() {
    DiviShareTheme {
        NewProjectContent(
            state = NewProjectUiState(
                title = "",
                projectType = DEFAULT_GROUP_ICON
            ),
            onIntent = {}
        )
    }
}
