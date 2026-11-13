package com.jrb.divishare.presentation.screens.newproject

import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.common.BaseContract

data class NewProjectUiState(
    val title: String = "",
    val projectType: String = "general",
    val participants: List<Profile> = emptyList(),
    val isLoading: Boolean = false,
    val isCreateButtonEnabled: Boolean = false,

    // Modales
    val showManualAddSheet: Boolean = false,
    val showContactsSheet: Boolean = false,
    val showIconPicker: Boolean = false,

    // Sincronización
    val isSyncingContacts: Boolean = false,

    // Inputs
    val manualName: String = "",
    val searchQuery: String = "",
    val availableContacts: List<SelectableProfile> = emptyList(),

    val error: String? = null
) : BaseContract.UiState

data class SelectableProfile(val profile: Profile, val isSelected: Boolean = false)

sealed class NewProjectUiIntent : BaseContract.UiIntent {
    data class TitleChanged(val title: String) : NewProjectUiIntent()
    data class TypeChanged(val type: String) : NewProjectUiIntent()
    data object ClickIconPicker : NewProjectUiIntent()
    data object ClickBack : NewProjectUiIntent()
    data object DismissSheets : NewProjectUiIntent()

    // Participantes
    data object ClickAddManually : NewProjectUiIntent()
    data object ClickAddFromContacts : NewProjectUiIntent()
    data object ClickSyncContacts : NewProjectUiIntent() // NUEVO INTENT
    data class ManualNameChanged(val name: String) : NewProjectUiIntent()
    data object SubmitManualAdd : NewProjectUiIntent()
    data class ToggleContactSelection(val id: String) : NewProjectUiIntent()
    data class RemoveParticipant(val id: String) : NewProjectUiIntent()
    data class SearchQueryChanged(val query: String) : NewProjectUiIntent()

    data object ClickCreate : NewProjectUiIntent()
}

sealed class NewProjectUiEffect : BaseContract.UiEffect {
    data object NavigateBack : NewProjectUiEffect()
    data class NavigateToProject(val projectId: Int) : NewProjectUiEffect()
}