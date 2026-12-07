package com.jrb.divishare.presentation.screens.project

import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.Invitation
import com.jrb.divishare.domain.model.MAX_INVITATION_USES
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.EmailSearch
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.screens.newproject.ContactsStatus
import com.jrb.divishare.presentation.screens.newproject.SelectableContact

enum class BalanceStatus { CHECKING, VERIFIED, CORRECTED, OFFLINE }

enum class SettlementKind { PAID, WAIVED }

// A payment waiting for the user's confirmation
data class PendingSettlement(val transfer: Transfer, val kind: SettlementKind)

data class ProjectUiState(
    val isLoading: Boolean = true,
    val groupId: String = "",
    val currentUserId: String? = null,
    // Setting: shows the name a member had before taking over a placeholder
    val showPreviousNames: Boolean = true,
    // Amounts get an approximate value in this currency when the rates are known
    val preferredCurrency: String = DEFAULT_CURRENCY,
    val rates: ExchangeRates? = null,
    val group: Group? = null,
    val expenses: List<Expense> = emptyList(),
    val totalSpentCents: Long = 0L,
    // Member id -> cents. Positive: the member is owed money.
    val balances: Map<String, Long> = emptyMap(),
    val transfers: List<Transfer> = emptyList(),
    val balanceStatus: BalanceStatus = BalanceStatus.CHECKING,
    // The debt whose detail is open
    val selectedTransfer: Transfer? = null,
    val pendingSettlement: PendingSettlement? = null,
    val isRegisteringSettlement: Boolean = false,
    val showInvitation: Boolean = false,
    val invitation: Invitation? = null,
    // Nothing is generated until the person says how many people can join
    val invitationMaxUses: Int? = null,
    val isCreatingInvitation: Boolean = false,
    val showLeaveConfirmation: Boolean = false,
    // Adding people to the group
    val showAddMemberOptions: Boolean = false,
    val showManualAddSheet: Boolean = false,
    val showContactsSheet: Boolean = false,
    val manualName: String = "",
    val isManualNameInvalid: Boolean = false,
    val manualEmail: String = "",
    val emailSearch: EmailSearch = EmailSearch.Idle,
    val isAddingMember: Boolean = false,
    val searchQuery: String = "",
    val contactsStatus: ContactsStatus = ContactsStatus.IDLE,
    val availableContacts: List<SelectableContact> = emptyList(),
    val contactsError: UiText? = null,
    val skippedLocalNumbers: Boolean = false,
    val isLeaving: Boolean = false
) : BaseContract.UiState {
    val isLastRegisteredMember: Boolean get() = group?.isLastRegisteredMember(currentUserId) == true
}

sealed class ProjectUiIntent : BaseContract.UiIntent {
    data class LoadProject(val groupId: String) : ProjectUiIntent()
    data object ClickBack : ProjectUiIntent()
    data object ClickCreateExpense : ProjectUiIntent()
    data class ClickExpense(val expenseId: String) : ProjectUiIntent()
    data class ClickSettle(val transfer: Transfer, val kind: SettlementKind) : ProjectUiIntent()
    data object ConfirmSettlement : ProjectUiIntent()
    data object DismissSettlement : ProjectUiIntent()
    data object ClickActivity : ProjectUiIntent()
    data object ClickInvite : ProjectUiIntent()
    data object ClickAddMember : ProjectUiIntent()
    data object ClickAddManually : ProjectUiIntent()
    data object ClickAddFromContacts : ProjectUiIntent()
    data object DismissAddMember : ProjectUiIntent()
    data class ManualNameChanged(val name: String) : ProjectUiIntent()
    data class ManualEmailChanged(val email: String) : ProjectUiIntent()
    data object SearchByEmail : ProjectUiIntent()
    data object SubmitManualAdd : ProjectUiIntent()
    data object ClickSyncContacts : ProjectUiIntent()
    data class ContactsPermissionResult(val granted: Boolean) : ProjectUiIntent()
    data class SearchQueryChanged(val query: String) : ProjectUiIntent()
    data class AddContact(val userId: String) : ProjectUiIntent()
    data class ClickTransfer(val transfer: Transfer) : ProjectUiIntent()
    data object DismissTransfer : ProjectUiIntent()
    data class InvitationUsesChanged(val uses: Int?) : ProjectUiIntent()
    data object CreateInvitation : ProjectUiIntent()
    data object DismissInvitation : ProjectUiIntent()
    data object ClickLeave : ProjectUiIntent()
    data object ConfirmLeave : ProjectUiIntent()
    data object DismissLeave : ProjectUiIntent()
}

sealed class ProjectUiEffect : BaseContract.UiEffect {
    data object NavigateBack : ProjectUiEffect()
    data class NavigateToNewExpense(val groupId: String) : ProjectUiEffect()
    data class NavigateToActivity(val groupId: String) : ProjectUiEffect()
    data class NavigateToExpenseDetail(val expenseId: String) : ProjectUiEffect()
    data object RequestContactsPermission : ProjectUiEffect()
    data class ShowError(val message: UiText) : ProjectUiEffect()
    data class ShowSuccess(val message: UiText) : ProjectUiEffect()
}

internal val INVITATION_USES_RANGE = 1..MAX_INVITATION_USES
