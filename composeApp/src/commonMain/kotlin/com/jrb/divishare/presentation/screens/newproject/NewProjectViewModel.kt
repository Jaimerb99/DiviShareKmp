package com.jrb.divishare.presentation.screens.newproject

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.domain.usecase.auth.GetUserIdUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import kotlinx.coroutines.launch
import kotlin.time.Clock

class NewProjectViewModel(
    private val groupRepository: GroupRepository,
    private val getUserIdUseCase: GetUserIdUseCase,
    private val userRepository: UserRepository // <-- NUEVA INYECCIÓN
) : BaseViewModel<NewProjectUiState, NewProjectUiIntent, NewProjectUiEffect>() {

    override val initialState = NewProjectUiState()

    init {
        // Al arrancar, podemos dejar la lista vacía hasta que le den a sincronizar
        // Opcionalmente podrías llamar a fetchProfiles() aquí mismo
    }

    override fun reduce(intent: NewProjectUiIntent) {
        when (intent) {
            is NewProjectUiIntent.TitleChanged -> updateState { copy(title = intent.title).validate() }
            is NewProjectUiIntent.TypeChanged -> updateState { copy(projectType = intent.type, showIconPicker = false) }
            is NewProjectUiIntent.ClickIconPicker -> updateState { copy(showIconPicker = true) }
            is NewProjectUiIntent.DismissSheets -> updateState {
                copy(showManualAddSheet = false, showContactsSheet = false, showIconPicker = false)
            }
            is NewProjectUiIntent.ManualNameChanged -> updateState { copy(manualName = intent.name) }
            is NewProjectUiIntent.SubmitManualAdd -> addManual()
            is NewProjectUiIntent.ToggleContactSelection -> toggleContact(intent.id)
            is NewProjectUiIntent.RemoveParticipant -> removeParticipant(intent.id)
            is NewProjectUiIntent.SearchQueryChanged -> updateState { copy(searchQuery = intent.query) }
            is NewProjectUiIntent.ClickBack -> sendEffect(NewProjectUiEffect.NavigateBack)
            is NewProjectUiIntent.ClickCreate -> createProject()
            is NewProjectUiIntent.ClickAddManually -> updateState { copy(showManualAddSheet = true) }
            is NewProjectUiIntent.ClickAddFromContacts -> openContactsSheet()
            is NewProjectUiIntent.ClickSyncContacts -> handleSyncContacts()
        }
    }

    private fun createProject() {
        val title = currentState.title
        if (title.isBlank()) return

        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val userId = getUserIdUseCase()
            if (userId == null) {
                updateState { copy(isLoading = false) }
                return@launch
            }

            val inviteCode = "DS-${(1000..9999).random()}"

            val result = groupRepository.createGroup(
                name = title,
                currency = "EUR",
                type = currentState.projectType,
                inviteCode = inviteCode,
                creatorUserId = userId,
                participants = currentState.participants
            )

            when (result) {
                is DiviResult.Success -> {
                    // TODO: Aquí en el futuro deberíamos registrar a los demás participants en Supabase
                    sendEffect(NewProjectUiEffect.NavigateToProject(result.data.id))
                }
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false) }
                }
            }
        }
    }

    private fun openContactsSheet() {
        val participantIds = currentState.participants.map { it.id }.toSet()
        val syncedContacts = currentState.availableContacts.map {
            it.copy(isSelected = participantIds.contains(it.profile.id))
        }
        updateState { copy(showContactsSheet = true, availableContacts = syncedContacts) }
    }

    private fun handleSyncContacts() {
        viewModelScope.launch {
            updateState { copy(isSyncingContacts = true) }

            val currentUserId = getUserIdUseCase()

            when (val result = userRepository.getAllProfiles()) {
                is DiviResult.Success -> {
                    val realProfiles = result.data.filter { it.id != currentUserId }

                    val participantIds = currentState.participants.map { it.id }.toSet()

                    val finalList = realProfiles.map {
                        SelectableProfile(
                            profile = it,
                            isSelected = participantIds.contains(it.id)
                        )
                    }

                    updateState { copy(availableContacts = finalList, isSyncingContacts = false) }
                }
                is DiviResult.Error -> {
                    // En caso de error, quitamos el loading
                    updateState { copy(isSyncingContacts = false) }
                }
            }
        }
    }

    private fun addManual() {
        if (currentState.manualName.isBlank()) return
        val timestamp = Clock.System.now().toEpochMilliseconds()
        val profile = Profile(id = "manual_$timestamp", name = currentState.manualName)
        updateState {
            copy(participants = participants + profile, showManualAddSheet = false, manualName = "").validate()
        }
    }

    private fun toggleContact(id: String) {
        val newList = currentState.availableContacts.map {
            if (it.profile.id == id) it.copy(isSelected = !it.isSelected) else it
        }

        val unselectedContactIds = newList.filter { !it.isSelected }.map { it.profile.id }.toSet()
        val selectedContacts = newList.filter { it.isSelected }.map { it.profile }
        val keptParticipants = currentState.participants.filter { it.id !in unselectedContactIds }
        val keptParticipantIds = keptParticipants.map { it.id }.toSet()
        val newParticipantsToAdd = selectedContacts.filter { it.id !in keptParticipantIds }

        updateState {
            copy(availableContacts = newList, participants = keptParticipants + newParticipantsToAdd).validate()
        }
    }

    private fun removeParticipant(id: String) {
        updateState {
            copy(participants = participants.filter { it.id != id }).validate()
        }
    }

    private fun NewProjectUiState.validate() =
        copy(isCreateButtonEnabled = title.isNotBlank() && participants.isNotEmpty())
}