package com.jrb.divishare.presentation.screens.newproject

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.repo.ContactsRepository
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.domain.usecase.groups.CreateGroupUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.EmailSearch
import com.jrb.divishare.presentation.common.lookUpContacts
import com.jrb.divishare.presentation.common.searchByEmail
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.GROUP_NAME_MAX_LENGTH
import com.jrb.divishare.utils.cutTo
import com.jrb.divishare.utils.generateUuid
import com.jrb.divishare.utils.isValidEmail
import com.jrb.divishare.utils.isValidPersonName
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

// Participants added by name have no account, so their id only lives until the group is created
private const val MANUAL_PARTICIPANT_PREFIX = "manual_"

class NewProjectViewModel(
    private val createGroupUseCase: CreateGroupUseCase,
    private val contactsRepository: ContactsRepository,
    private val settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository
) : BaseViewModel<NewProjectUiState, NewProjectUiIntent, NewProjectUiEffect>() {

    override val initialState = NewProjectUiState()

    init {
        viewModelScope.launch {
            val default = settingsRepository.observeSettings().first().defaultCurrency
            updateState { copy(currency = default) }
        }
        currencyRepository.observeRates()
            .onEach { rates -> rates?.let { updateState { copy(currencies = it.currencies) } } }
            .launchIn(viewModelScope)
    }

    override fun reduce(intent: NewProjectUiIntent) {
        when (intent) {
            is NewProjectUiIntent.TitleChanged ->
                updateState { copy(title = intent.title.cutTo(GROUP_NAME_MAX_LENGTH)).validate() }
            is NewProjectUiIntent.TypeChanged -> updateState { copy(projectType = intent.type, showIconPicker = false) }
            is NewProjectUiIntent.ClickIconPicker -> updateState { copy(showIconPicker = true) }
            is NewProjectUiIntent.ClickCurrency -> updateState { copy(showCurrencyPicker = true) }
            is NewProjectUiIntent.CurrencySelected -> updateState { copy(currency = intent.currency, showCurrencyPicker = false) }
            is NewProjectUiIntent.DismissSheets -> updateState {
                copy(
                    showManualAddSheet = false,
                    showContactsSheet = false,
                    showIconPicker = false,
                    showCurrencyPicker = false,
                    showJoinSheet = false,
                    showImportSheet = false
                )
            }
            is NewProjectUiIntent.ManualNameChanged -> updateState {
                copy(manualName = intent.name, isManualNameInvalid = intent.name.isNotBlank() && !isValidPersonName(intent.name.trim()))
            }
            is NewProjectUiIntent.ManualEmailChanged ->
                updateState { copy(manualEmail = intent.email, emailSearch = EmailSearch.Idle) }
            is NewProjectUiIntent.SearchByEmail -> searchByEmail()
            is NewProjectUiIntent.SubmitManualAdd -> addManual()
            is NewProjectUiIntent.ToggleContactSelection -> toggleContact(intent.id)
            is NewProjectUiIntent.RemoveParticipant -> removeParticipant(intent.id)
            is NewProjectUiIntent.SearchQueryChanged -> updateState { copy(searchQuery = intent.query) }
            is NewProjectUiIntent.ClickBack -> sendEffect(NewProjectUiEffect.NavigateBack)
            is NewProjectUiIntent.ClickCreate -> createProject()
            is NewProjectUiIntent.ClickJoinWithCode -> updateState { copy(showJoinSheet = true) }
            is NewProjectUiIntent.ClickImport -> updateState { copy(showImportSheet = true) }
            is NewProjectUiIntent.ClickAddManually ->
                updateState { copy(showManualAddSheet = true, manualEmail = "", emailSearch = EmailSearch.Idle) }
            is NewProjectUiIntent.ClickAddFromContacts -> updateState { copy(showContactsSheet = true) }
            is NewProjectUiIntent.ClickSyncContacts -> {
                updateState { copy(contactsStatus = ContactsStatus.LOADING) }
                sendEffect(NewProjectUiEffect.RequestContactsPermission)
            }
            is NewProjectUiIntent.ContactsPermissionResult ->
                if (intent.granted) findContacts() else updateState { copy(contactsStatus = ContactsStatus.DENIED) }
        }
    }

    private fun createProject() {
        val title = currentState.title.trim()
        if (title.isBlank() || currentState.isLoading) return

        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = createGroupUseCase(
                name = title,
                currency = currentState.currency,
                icon = currentState.projectType,
                otherMembers = currentState.participants.map { it.toNewMember() }
            )

            when (result) {
                // It goes on loading until the screen is gone: another tap meanwhile would make a second group
                is DiviResult.Success -> sendEffect(NewProjectUiEffect.NavigateToProject(result.data))
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false) }
                    sendEffect(NewProjectUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }

    private fun findContacts() {
        viewModelScope.launch {
            updateState { copy(contactsStatus = ContactsStatus.LOADING, contactsError = null) }
            val lookup = contactsRepository.lookUpContacts(currentState.participants.map { it.id }.toSet())
            updateState {
                copy(
                    contactsStatus = lookup.status,
                    availableContacts = lookup.contacts,
                    contactsError = lookup.error,
                    skippedLocalNumbers = lookup.skippedLocalNumbers
                )
            }
        }
    }

    private fun searchByEmail() {
        if (currentState.emailSearch == EmailSearch.Searching || !isValidEmail(currentState.manualEmail)) return
        updateState { copy(emailSearch = EmailSearch.Searching) }
        viewModelScope.launch {
            val result = contactsRepository.searchByEmail(currentState.manualEmail)
            updateState { copy(emailSearch = result) }
        }
    }

    // An account found by email is added as that person; otherwise the name typed is added as someone without an account
    private fun addManual() {
        val found = (currentState.emailSearch as? EmailSearch.Found)?.match
        val name = currentState.manualName.trim()
        val profile = when {
            found != null -> found.toProfile()
            isValidPersonName(name) -> Profile(id = MANUAL_PARTICIPANT_PREFIX + generateUuid(), name = name)
            else -> return
        }
        updateState {
            copy(
                participants = if (participants.any { it.id == profile.id }) participants else participants + profile,
                showManualAddSheet = false,
                manualName = "",
                isManualNameInvalid = false,
                manualEmail = "",
                emailSearch = EmailSearch.Idle
            ).validate()
        }
    }

    private fun toggleContact(userId: String) {
        val contacts = currentState.availableContacts.map {
            if (it.match.userId == userId) it.copy(isSelected = !it.isSelected) else it
        }
        val toggled = contacts.first { it.match.userId == userId }

        updateState {
            val others = participants.filter { it.id != userId }
            copy(
                availableContacts = contacts,
                participants = if (toggled.isSelected) others + toggled.match.toProfile() else others
            ).validate()
        }
    }

    private fun removeParticipant(id: String) {
        updateState {
            copy(
                participants = participants.filter { it.id != id },
                availableContacts = availableContacts.map { if (it.match.userId == id) it.copy(isSelected = false) else it }
            ).validate()
        }
    }

    private fun ContactMatch.toProfile() = Profile(id = userId, name = accountName, avatarUrl = avatarUrl)

    private fun Profile.toNewMember(): NewMember = NewMember(
        userId = id.takeUnless { it.startsWith(MANUAL_PARTICIPANT_PREFIX) },
        name = name
    )

    // The creator is added by the server, so a group can start with nobody else and be filled with an invitation code
    private fun NewProjectUiState.validate() = copy(isCreateButtonEnabled = title.isNotBlank())
}
