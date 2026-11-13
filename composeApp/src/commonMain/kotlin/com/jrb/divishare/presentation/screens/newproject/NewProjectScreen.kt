package com.jrb.divishare.presentation.screens.newproject

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.jrb.divishare.domain.model.*
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun NewProjectScreen(
    viewModel: NewProjectViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToProject: (Int) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is NewProjectUiEffect.NavigateBack -> onBack()
                is NewProjectUiEffect.NavigateToProject -> onNavigateToProject(effect.projectId)
            }
        }
    }

    NewProjectContent(
        state = state,
        onIntent = { viewModel.sendIntent(it) }
    )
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
            BackToolbar(
                title = stringResource(Res.string.new_project_appbar),
                onBack = { onIntent(NewProjectUiIntent.ClickBack) }
            )
        }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val isDesktop = maxWidth >= 800.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isDesktop) Modifier.widthIn(max = 500.dp).align(Alignment.TopCenter) else Modifier)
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
                                    placeholder = stringResource(Res.string.project_title_placeholder)
                                )
                            }

                            Surface(
                                onClick = { onIntent(NewProjectUiIntent.ClickIconPicker) },
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val currentIcon = Group(id = 0, name = "", type = state.projectType).icon
                                    Image(
                                        painter = painterResource(currentIcon),
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        colorFilter = ColorFilter.tint(Color.White)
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
                }

                TextButtonBox(
                    modifier = Modifier.align(Alignment.CenterHorizontally).width(200.dp).height(48.dp),
                    text = stringResource(Res.string.create_btn),
                    enabled = state.isCreateButtonEnabled && !state.isLoading,
                    onClick = { onIntent(NewProjectUiIntent.ClickCreate) }
                )
            }
        }


        if (state.showIconPicker) {
            IconPickerDialog(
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
                onNameChange = { onIntent(NewProjectUiIntent.ManualNameChanged(it)) },
                onAddClick = { onIntent(NewProjectUiIntent.SubmitManualAdd) },
                onDismiss = { onIntent(NewProjectUiIntent.DismissSheets) }
            )
        }

        if (state.showContactsSheet) {
            AddFromContactsSheet(
                searchQuery = state.searchQuery,
                onSearchQueryChange = { onIntent(NewProjectUiIntent.SearchQueryChanged(it)) },
                isSyncingContacts = state.isSyncingContacts,
                onSyncContactsClick = { onIntent(NewProjectUiIntent.ClickSyncContacts) },
                availableContacts = state.availableContacts,
                onContactToggle = { onIntent(NewProjectUiIntent.ToggleContactSelection(it)) },
                //onAddSelectedClick = { onIntent(NewProjectUiIntent.SubmitSelectedContacts) },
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
            state = NewProjectUiState(title = ""),
            onIntent = {}
        )
    }
}