package com.jrb.divishare.presentation.screens.project

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.GroupDetail
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.SettlementMethod
import com.jrb.divishare.domain.model.suggestTransfers
import com.jrb.divishare.domain.repo.ContactsRepository
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.domain.repo.SettlementRepository
import com.jrb.divishare.domain.repo.SyncRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.domain.usecase.groups.ObserveGroupDetailUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.EmailSearch
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.lookUpContacts
import com.jrb.divishare.presentation.common.searchByEmail
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.presentation.screens.newproject.ContactsStatus
import com.jrb.divishare.utils.isValidEmail
import com.jrb.divishare.utils.isValidPersonName
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.balance_checking
import divishare.composeapp.generated.resources.balance_corrected
import divishare.composeapp.generated.resources.balance_no_network
import divishare.composeapp.generated.resources.balance_verified
import divishare.composeapp.generated.resources.settlement_registered
import divishare.composeapp.generated.resources.sync_pending
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString

class ProjectViewModel(
    private val observeGroupDetail: ObserveGroupDetailUseCase,
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository,
    private val settlementRepository: SettlementRepository,
    private val userRepository: UserRepository,
    private val contactsRepository: ContactsRepository,
    private val syncRepository: SyncRepository,
    settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository
) : BaseViewModel<ProjectUiState, ProjectUiIntent, ProjectUiEffect>() {

    override val initialState = ProjectUiState()

    // Set when the server disagrees with the device: its numbers are shown until the next check
    private var serverBalance: GroupBalance? = null

    init {
        settingsRepository.observeSettings()
            .onEach { settings ->
                updateState { copy(showPreviousNames = settings.showPreviousNames, preferredCurrency = settings.defaultCurrency) }
            }
            .launchIn(viewModelScope)

        // Once what was made here reaches the server the balance is checked against it again
        syncRepository.observeStatus()
            .map { it.pending }
            .distinctUntilChanged()
            .onEach { pending ->
                val hadPending = currentState.pendingChanges > 0
                updateState { copy(pendingChanges = pending) }
                val groupId = currentState.groupId
                if (hadPending && pending == 0 && groupId.isNotBlank()) viewModelScope.launch { verifyBalance(groupId) }
            }
            .launchIn(viewModelScope)

        currencyRepository.observeRates()
            .onEach { rates -> updateState { copy(rates = rates) } }
            .launchIn(viewModelScope)
    }

    override fun reduce(intent: ProjectUiIntent) {
        when (intent) {
            is ProjectUiIntent.LoadProject -> load(intent.groupId)
            is ProjectUiIntent.ClickBack -> sendEffect(ProjectUiEffect.NavigateBack)
            is ProjectUiIntent.ClickCreateExpense -> sendEffect(ProjectUiEffect.NavigateToNewExpense(currentState.groupId))
            is ProjectUiIntent.ClickExpense -> sendEffect(ProjectUiEffect.NavigateToExpenseDetail(intent.expenseId))
            is ProjectUiIntent.ClickTransfer -> updateState { copy(selectedTransfer = intent.transfer) }
            is ProjectUiIntent.DismissTransfer -> updateState { copy(selectedTransfer = null) }
            // The detail closes so the confirmation is not left behind it
            is ProjectUiIntent.ClickSettle -> updateState {
                copy(selectedTransfer = null, pendingSettlement = PendingSettlement(intent.transfer, intent.kind))
            }
            is ProjectUiIntent.DismissSettlement -> updateState { copy(pendingSettlement = null) }
            is ProjectUiIntent.ConfirmSettlement -> registerSettlement()
            is ProjectUiIntent.ClickBalanceStatus -> explainBalanceStatus()
            is ProjectUiIntent.ClickActivity -> sendEffect(ProjectUiEffect.NavigateToActivity(currentState.groupId))
            is ProjectUiIntent.ClickInvite -> openInvitation()
            is ProjectUiIntent.InvitationUsesChanged ->
                updateState { copy(invitationMaxUses = intent.uses?.coerceIn(INVITATION_USES_RANGE)) }
            is ProjectUiIntent.CreateInvitation -> createInvitation()
            is ProjectUiIntent.DismissInvitation -> updateState { copy(showInvitation = false) }
            is ProjectUiIntent.ClickAddMember -> updateState { copy(showAddMemberOptions = true) }
            is ProjectUiIntent.ClickAddManually -> updateState {
                copy(
                    showAddMemberOptions = false,
                    showManualAddSheet = true,
                    manualName = "",
                    isManualNameInvalid = false,
                    manualEmail = "",
                    emailSearch = EmailSearch.Idle
                )
            }
            is ProjectUiIntent.ClickAddFromContacts -> updateState { copy(showAddMemberOptions = false, showContactsSheet = true) }
            is ProjectUiIntent.DismissAddMember -> updateState {
                copy(showAddMemberOptions = false, showManualAddSheet = false, showContactsSheet = false)
            }
            is ProjectUiIntent.ManualNameChanged -> updateState {
                copy(manualName = intent.name, isManualNameInvalid = intent.name.isNotBlank() && !isValidPersonName(intent.name.trim()))
            }
            is ProjectUiIntent.ManualEmailChanged -> updateState { copy(manualEmail = intent.email, emailSearch = EmailSearch.Idle) }
            is ProjectUiIntent.SearchByEmail -> searchByEmail()
            is ProjectUiIntent.SubmitManualAdd -> addManual()
            is ProjectUiIntent.SearchQueryChanged -> updateState { copy(searchQuery = intent.query) }
            is ProjectUiIntent.ClickSyncContacts -> {
                updateState { copy(contactsStatus = ContactsStatus.LOADING) }
                sendEffect(ProjectUiEffect.RequestContactsPermission)
            }
            is ProjectUiIntent.ContactsPermissionResult ->
                if (intent.granted) findContacts() else updateState { copy(contactsStatus = ContactsStatus.DENIED) }
            is ProjectUiIntent.AddContact -> addContact(intent.userId)
            is ProjectUiIntent.ClickMember -> selectMember(intent.memberId)
            is ProjectUiIntent.ClickRemoveMember -> updateState { copy(showRemoveMemberConfirmation = true) }
            is ProjectUiIntent.DismissRemoveMember -> updateState { copy(showRemoveMemberConfirmation = false, selectedMemberId = null) }
            is ProjectUiIntent.ConfirmRemoveMember -> removeSelectedMember()
            is ProjectUiIntent.ClickLeave -> updateState { copy(showLeaveConfirmation = true) }
            is ProjectUiIntent.DismissLeave -> updateState { copy(showLeaveConfirmation = false) }
            is ProjectUiIntent.ConfirmLeave -> leave()
        }
    }

    private fun load(groupId: String) {
        if (groupId.isBlank() || groupId == currentState.groupId) return
        updateState { copy(groupId = groupId, isLoading = true) }

        viewModelScope.launch {
            val profile = userRepository.observeProfile().filterNotNull().first()
            updateState { copy(currentUserId = profile.id) }
        }

        observeGroupDetail(groupId).onEach(::applyDetail).launchIn(viewModelScope)

        viewModelScope.launch {
            refreshAll(groupId)
            updateState { copy(isLoading = false) }
        }
    }

    private fun applyDetail(detail: GroupDetail) {
        val server = serverBalance
        updateState {
            copy(
                isLoading = false,
                group = detail.group,
                expenses = detail.expenses,
                totalSpentCents = detail.totalSpentCents,
                balances = server?.balances ?: detail.balances,
                transfers = server?.transfers ?: suggestTransfers(detail.balances)
            )
        }
    }

    private suspend fun refreshAll(groupId: String) {
        coroutineScope {
            listOf(
                async { groupRepository.refreshGroups() },
                async { expenseRepository.refreshExpenses(groupId) },
                async { settlementRepository.refreshSettlements(groupId) }
            ).awaitAll()
        }
        verifyBalance(groupId)
    }

    // The device computes the balance on its own; the server's one is only used when they differ
    private suspend fun verifyBalance(groupId: String) {
        updateState { copy(balanceStatus = BalanceStatus.CHECKING) }
        val local = observeGroupDetail(groupId).first()

        when (val result = groupRepository.fetchBalance(groupId)) {
            is DiviResult.Success -> {
                val server = result.data
                if (sameBalances(local.balances, server.balances)) {
                    serverBalance = null
                    updateState { copy(balanceStatus = BalanceStatus.VERIFIED) }
                } else {
                    serverBalance = server
                    updateState {
                        copy(balances = server.balances, transfers = server.transfers, balanceStatus = BalanceStatus.CORRECTED)
                    }
                }
            }
            is DiviResult.Error -> {
                serverBalance = null
                updateState { copy(balanceStatus = BalanceStatus.OFFLINE) }
            }
        }
    }

    private fun explainBalanceStatus() {
        val status = currentState.shownBalanceStatus
        viewModelScope.launch {
            val message = when (status) {
                BalanceStatus.CHECKING -> UiText.Resource(Res.string.balance_checking)
                BalanceStatus.VERIFIED -> UiText.Resource(Res.string.balance_verified)
                BalanceStatus.CORRECTED -> UiText.Resource(Res.string.balance_corrected)
                BalanceStatus.OFFLINE -> UiText.Resource(Res.string.balance_no_network)
                BalanceStatus.PENDING -> currentState.pendingChanges.let {
                    UiText.Dynamic(getPluralString(Res.plurals.sync_pending, it, it))
                }
            }
            sendEffect(ProjectUiEffect.ShowInfo(message))
        }
    }

    private fun sameBalances(local: Map<String, Long>, server: Map<String, Long>): Boolean =
        (local.keys + server.keys).all { (local[it] ?: 0L) == (server[it] ?: 0L) }

    private fun registerSettlement() {
        val pending = currentState.pendingSettlement ?: return
        if (currentState.isRegisteringSettlement) return
        val transfer = pending.transfer
        val groupId = currentState.groupId

        updateState { copy(isRegisteringSettlement = true) }
        viewModelScope.launch {
            val result = settlementRepository.createSettlement(
                NewSettlement(
                    groupId = groupId,
                    payerId = transfer.fromMemberId,
                    receiverId = transfer.toMemberId,
                    amountCents = transfer.amountCents,
                    method = if (pending.kind == SettlementKind.WAIVED) SettlementMethod.WAIVED else SettlementMethod.PAID
                )
            )
            updateState { copy(isRegisteringSettlement = false, pendingSettlement = null) }

            when (result) {
                is DiviResult.Success -> {
                    serverBalance = null
                    sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(Res.string.settlement_registered)))
                    verifyBalance(groupId)
                }
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun findContacts() {
        viewModelScope.launch {
            updateState { copy(contactsStatus = ContactsStatus.LOADING, contactsError = null) }
            val memberIds = currentState.group?.members.orEmpty().mapNotNull { it.userId }.toSet()
            val lookup = contactsRepository.lookUpContacts(memberIds)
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
        val member = when {
            found != null -> NewMember(userId = found.userId, name = found.accountName)
            isValidPersonName(name) -> NewMember(userId = null, name = name)
            else -> return
        }
        addMember(member) {
            updateState {
                copy(
                    showManualAddSheet = false,
                    manualName = "",
                    isManualNameInvalid = false,
                    manualEmail = "",
                    emailSearch = EmailSearch.Idle
                )
            }
        }
    }

    private fun addContact(userId: String) {
        val contact = currentState.availableContacts.firstOrNull { it.match.userId == userId } ?: return
        if (contact.isSelected) return
        addMember(NewMember(userId = userId, name = contact.match.accountName)) {
            updateState {
                copy(availableContacts = availableContacts.map { if (it.match.userId == userId) it.copy(isSelected = true) else it })
            }
        }
    }

    private fun addMember(member: NewMember, onAdded: () -> Unit) {
        if (currentState.isAddingMember) return
        updateState { copy(isAddingMember = true) }
        viewModelScope.launch {
            val result = groupRepository.addMembers(currentState.groupId, listOf(member))
            updateState { copy(isAddingMember = false) }
            when (result) {
                is DiviResult.Success -> onAdded()
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun openInvitation() {
        updateState { copy(showInvitation = true, invitation = null, invitationMaxUses = null) }
    }

    private fun createInvitation() {
        val maxUses = currentState.invitationMaxUses ?: return
        if (currentState.isCreatingInvitation) return
        updateState { copy(isCreatingInvitation = true) }
        viewModelScope.launch {
            val result = groupRepository.createInvitation(currentState.groupId, maxUses)
            updateState { copy(isCreatingInvitation = false) }
            when (result) {
                is DiviResult.Success -> updateState { copy(invitation = result.data) }
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    // Tapping a card of somebody the creator can remove shakes it; tapping it again puts it back
    private fun selectMember(memberId: String) {
        val state = currentState
        val member = state.group?.members?.firstOrNull { it.id == memberId } ?: return
        if (!state.canRemoveMembers || member.userId == state.currentUserId || member.hasLeft) return
        updateState {
            if (selectedMemberId == memberId) copy(selectedMemberId = null)
            else copy(selectedMemberId = memberId, memberShakeTrigger = memberShakeTrigger + 1)
        }
    }

    private fun removeSelectedMember() {
        val memberId = currentState.selectedMemberId ?: return
        if (currentState.isRemovingMember) return
        updateState { copy(isRemovingMember = true) }
        viewModelScope.launch {
            val result = groupRepository.removeMember(currentState.groupId, memberId)
            updateState { copy(isRemovingMember = false, showRemoveMemberConfirmation = false, selectedMemberId = null) }
            if (result is DiviResult.Error) sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
        }
    }

    private fun leave() {
        if (currentState.isLeaving) return
        updateState { copy(isLeaving = true) }
        viewModelScope.launch {
            val result = groupRepository.leaveGroup(currentState.groupId)
            updateState { copy(isLeaving = false, showLeaveConfirmation = false) }
            when (result) {
                is DiviResult.Success -> sendEffect(ProjectUiEffect.NavigateBack)
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }
}
