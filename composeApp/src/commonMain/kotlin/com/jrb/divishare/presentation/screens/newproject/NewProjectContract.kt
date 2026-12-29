package com.jrb.divishare.presentation.screens.newproject

import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.FallbackCurrencies
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.EmailSearch
import com.jrb.divishare.presentation.common.UiText

enum class ContactsStatus { IDLE, LOADING, LOADED, DENIED, UNAVAILABLE, FAILED }

data class SelectableContact(val match: ContactMatch, val isSelected: Boolean = false)

data class NewProjectUiState(
    val title: String = "",
    val projectType: String = "general",
    // Starts as the default currency of the settings; it cannot be changed once the group exists
    val currency: String = DEFAULT_CURRENCY,
    val currencies: List<String> = FallbackCurrencies,
    val participants: List<Profile> = emptyList(),
    val isLoading: Boolean = false,
    val isCreateButtonEnabled: Boolean = false,

    // Modales
    val showManualAddSheet: Boolean = false,
    val showContactsSheet: Boolean = false,
    val showJoinSheet: Boolean = false,
    val showImportSheet: Boolean = false,
    val showIconPicker: Boolean = false,
    val showCurrencyPicker: Boolean = false,

    // Inputs
    val manualName: String = "",
    val isManualNameInvalid: Boolean = false,
    val manualEmail: String = "",
    val emailSearch: EmailSearch = EmailSearch.Idle,
    val searchQuery: String = "",

    // Contacts of the device that already use the app
    val contactsStatus: ContactsStatus = ContactsStatus.IDLE,
    val availableContacts: List<SelectableContact> = emptyList(),
    val contactsError: UiText? = null,
    val skippedLocalNumbers: Boolean = false
) : BaseContract.UiState

sealed class NewProjectUiIntent : BaseContract.UiIntent {
    data class TitleChanged(val title: String) : NewProjectUiIntent()
    data class TypeChanged(val type: String) : NewProjectUiIntent()
    data object ClickIconPicker : NewProjectUiIntent()
    data object ClickCurrency : NewProjectUiIntent()
    data class CurrencySelected(val currency: String) : NewProjectUiIntent()
    data object ClickBack : NewProjectUiIntent()
    data object DismissSheets : NewProjectUiIntent()

    // Participantes
    data object ClickAddManually : NewProjectUiIntent()
    data object ClickAddFromContacts : NewProjectUiIntent()
    data object ClickSyncContacts : NewProjectUiIntent()
    data class ContactsPermissionResult(val granted: Boolean) : NewProjectUiIntent()
    data class ManualNameChanged(val name: String) : NewProjectUiIntent()
    data class ManualEmailChanged(val email: String) : NewProjectUiIntent()
    data object SearchByEmail : NewProjectUiIntent()
    data object SubmitManualAdd : NewProjectUiIntent()
    data class ToggleContactSelection(val id: String) : NewProjectUiIntent()
    data class RemoveParticipant(val id: String) : NewProjectUiIntent()
    data class SearchQueryChanged(val query: String) : NewProjectUiIntent()

    data object ClickCreate : NewProjectUiIntent()
    data object ClickImport : NewProjectUiIntent()
    data object ClickJoinWithCode : NewProjectUiIntent()
}

sealed class NewProjectUiEffect : BaseContract.UiEffect {
    data object NavigateBack : NewProjectUiEffect()
    data class NavigateToProject(val projectId: String) : NewProjectUiEffect()
    data object RequestContactsPermission : NewProjectUiEffect()
    data class ShowError(val message: UiText) : NewProjectUiEffect()
}
