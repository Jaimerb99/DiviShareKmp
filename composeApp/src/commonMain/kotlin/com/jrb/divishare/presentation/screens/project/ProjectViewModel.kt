package com.jrb.divishare.presentation.screens.project

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.GroupDetail
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.PaymentOutcome
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.SettlementMethod
import com.jrb.divishare.domain.model.SyncState
import com.jrb.divishare.domain.model.transfersLeft
import com.jrb.divishare.domain.repo.ActivityRepository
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
import com.jrb.divishare.utils.GROUP_NAME_MAX_LENGTH
import com.jrb.divishare.utils.cleanAmountInput
import com.jrb.divishare.utils.cutTo
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.formatPercentage
import com.jrb.divishare.utils.isValidEmail
import com.jrb.divishare.utils.isValidPersonName
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.balance_checking
import divishare.composeapp.generated.resources.balance_corrected
import divishare.composeapp.generated.resources.balance_no_network
import divishare.composeapp.generated.resources.balance_verified
import divishare.composeapp.generated.resources.expense_deleted
import divishare.composeapp.generated.resources.expense_deleted_can_return
import divishare.composeapp.generated.resources.expense_restored
import divishare.composeapp.generated.resources.group_archived
import divishare.composeapp.generated.resources.group_saved
import divishare.composeapp.generated.resources.group_unarchived
import divishare.composeapp.generated.resources.recurring_stopped
import divishare.composeapp.generated.resources.remind_sent
import divishare.composeapp.generated.resources.settlement_account_closed
import divishare.composeapp.generated.resources.settlement_confirmed
import divishare.composeapp.generated.resources.settlement_debt_changed
import divishare.composeapp.generated.resources.settlement_not_counted
import divishare.composeapp.generated.resources.settlement_registered
import divishare.composeapp.generated.resources.settlement_to_confirm
import divishare.composeapp.generated.resources.settlement_undone
import divishare.composeapp.generated.resources.sync_pending
import divishare.composeapp.generated.resources.usual_split_saved
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString

private const val SHEET_CLOSES_MS = 150L

class ProjectViewModel(
    private val observeGroupDetail: ObserveGroupDetailUseCase,
    private val groupRepository: GroupRepository,
    private val settlementRepository: SettlementRepository,
    private val userRepository: UserRepository,
    private val contactsRepository: ContactsRepository,
    private val syncRepository: SyncRepository,
    private val expenseRepository: ExpenseRepository,
    private val activityRepository: ActivityRepository,
    settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository
) : BaseViewModel<ProjectUiState, ProjectUiIntent, ProjectUiEffect>() {

    override val initialState = ProjectUiState()

    // Set when the server disagrees with the device: its numbers are shown until the next check
    private var serverBalance: GroupBalance? = null
    // What the device had when it was set: once that changes, the numbers of the server are old
    private var correctedFrom: Map<String, Long>? = null

    private var checkWhenSent = false
    private var isClosed = false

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
                if ((hadPending || checkWhenSent) && pending == 0 && groupId.isNotBlank()) viewModelScope.launch {
                    verifyBalance(groupId)
                    // One that has just been added may repeat
                    refreshRecurring(groupId)
                }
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
            is ProjectUiIntent.ClickExpense -> openExpense(intent.expenseId)
            is ProjectUiIntent.DismissExpense -> updateState { copy(openExpenseId = null, openReceipt = null) }
            is ProjectUiIntent.EditExpense -> currentState.openExpenseId?.let {
                updateState { copy(openExpenseId = null, openReceipt = null) }
                // Leaving with the sheet still open, whoever listens to the screen in the browser would go on hearing it
                viewModelScope.launch {
                    delay(SHEET_CLOSES_MS)
                    sendEffect(ProjectUiEffect.NavigateToExpenseDetail(it))
                }
            }
            is ProjectUiIntent.ClickReceipt -> updateState { copy(showReceipt = true) }
            is ProjectUiIntent.DismissReceipt -> updateState { copy(showReceipt = false) }
            is ProjectUiIntent.ClickDeleteExpense -> updateState { copy(expenseToDelete = openExpense, openExpenseId = null, openReceipt = null) }
            is ProjectUiIntent.DismissDeleteExpense -> updateState { copy(expenseToDelete = null) }
            is ProjectUiIntent.ConfirmDeleteExpense -> deleteExpense()
            is ProjectUiIntent.ClickMore -> updateState { copy(showMore = true) }
            is ProjectUiIntent.DismissMore -> updateState { copy(showMore = false) }
            is ProjectUiIntent.ClickEdit -> updateState { copy(showMore = false, edited = group?.let { GroupLook(it.name, it.icon) }) }
            is ProjectUiIntent.EditChanged -> updateState { copy(edited = intent.look.copy(name = intent.look.name.cutTo(GROUP_NAME_MAX_LENGTH))) }
            is ProjectUiIntent.DismissEdit -> updateState { copy(edited = null) }
            is ProjectUiIntent.SaveEdit -> saveLook()
            is ProjectUiIntent.ClickUsualSplit -> updateState {
                copy(showMore = false, weightDrafts = group?.members.orEmpty().filter { !it.hasLeft }.associate { it.id to formatPercentage(it.weight) })
            }
            is ProjectUiIntent.WeightChanged -> updateState { copy(weightDrafts = weightDrafts?.plus(intent.memberId to intent.weight.cleanAmountInput())) }
            is ProjectUiIntent.ResetWeights -> updateState { copy(weightDrafts = weightDrafts?.mapValues { "1" }) }
            is ProjectUiIntent.SaveWeights -> saveWeights()
            is ProjectUiIntent.DismissUsualSplit -> updateState { copy(weightDrafts = null) }
            is ProjectUiIntent.ClickDeleted -> lookAtDeleted()
            is ProjectUiIntent.RestoreExpense -> restore(intent.expense)
            is ProjectUiIntent.DismissDeleted -> updateState { copy(deleted = null) }
            is ProjectUiIntent.ToggleArchived -> toggleArchived()
            is ProjectUiIntent.ToggleAllTransfers -> updateState { copy(showAllTransfers = !showAllTransfers) }
            is ProjectUiIntent.ToggleAllPayments -> updateState { copy(showAllPayments = !showAllPayments) }
            is ProjectUiIntent.ClickTransfer -> updateState { copy(selectedTransfer = intent.transfer) }
            is ProjectUiIntent.DismissTransfer -> updateState { copy(selectedTransfer = null) }
            // The detail closes so the confirmation is not left behind it
            is ProjectUiIntent.ClickSettle -> updateState {
                copy(selectedTransfer = null, pendingSettlement = PendingSettlement(intent.transfer, intent.kind, intent.transfer.amountCents.formatCents()))
            }
            is ProjectUiIntent.SettlementAmountChanged -> updateState {
                copy(pendingSettlement = pendingSettlement?.copy(amount = intent.amount.cleanAmountInput()))
            }
            is ProjectUiIntent.DismissSettlement -> updateState { copy(pendingSettlement = null) }
            is ProjectUiIntent.ConfirmSettlement -> registerSettlement()
            // The sheet of the account would be on top of the question
            is ProjectUiIntent.ClickUndoSettlement -> updateState { copy(settlementToUndo = intent.settlement, openAccount = null) }
            is ProjectUiIntent.ConfirmPayment -> confirmPayment(intent.payment)
            is ProjectUiIntent.SetReviewsPayments -> viewModelScope.launch { groupRepository.setReviewsPayments(currentState.groupId, intent.reviews) }
            is ProjectUiIntent.ClickAccount -> updateState { copy(openAccount = intent.closedAt) }
            is ProjectUiIntent.DismissAccount -> updateState { copy(openAccount = null) }
            is ProjectUiIntent.ToggleAllAccounts -> updateState { copy(showAllAccounts = !showAllAccounts) }
            is ProjectUiIntent.DismissUndoSettlement -> updateState { copy(settlementToUndo = null) }
            is ProjectUiIntent.ConfirmUndoSettlement -> undoSettlement()
            is ProjectUiIntent.ExpenseQueryChanged -> updateState { copy(expenseQuery = intent.query) }
            is ProjectUiIntent.ExpenseCategoryChanged -> updateState { copy(expenseCategory = intent.category) }
            is ProjectUiIntent.ClickStats -> updateState { copy(showStats = true, showMore = false) }
            is ProjectUiIntent.DismissStats -> updateState { copy(showStats = false) }
            is ProjectUiIntent.ClickRemind -> remind(intent.memberId)
            is ProjectUiIntent.ClickStopRecurring -> updateState { copy(recurringToStop = intent.expense) }
            is ProjectUiIntent.DismissStopRecurring -> updateState { copy(recurringToStop = null) }
            is ProjectUiIntent.ConfirmStopRecurring -> stopRecurring()
            is ProjectUiIntent.ClickBalanceStatus -> explainBalanceStatus()
            is ProjectUiIntent.ClickActivity -> sendEffect(ProjectUiEffect.NavigateToActivity(currentState.groupId))
            is ProjectUiIntent.ClickInvite -> openInvitation()
            is ProjectUiIntent.InvitationUsesChanged ->
                updateState { copy(invitationMaxUses = intent.uses?.coerceIn(INVITATION_USES_RANGE)) }
            is ProjectUiIntent.ClickInvitationUses -> updateState { copy(isChoosingUses = true) }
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
            is ProjectUiIntent.ClickLeave -> updateState { copy(showLeaveConfirmation = true, showMore = false) }
            is ProjectUiIntent.DismissLeave -> updateState { copy(showLeaveConfirmation = false) }
            is ProjectUiIntent.ConfirmLeave -> leave()
        }
    }

    private fun load(groupId: String) {
        if (groupId.isBlank() || groupId == currentState.groupId) return
        updateState { copy(groupId = groupId, isLoading = true) }

        viewModelScope.launch {
            val profile = userRepository.observeProfile().filterNotNull().first()
            val isLocal = userRepository.observeIsLocalAccount().first()
            updateState { copy(currentUserId = profile.id, hasServerAccount = !isLocal) }
        }

        observeGroupDetail(groupId).onEach(::applyDetail).launchIn(viewModelScope)

        // Closed or left from another device, or the person was taken out of it: there is nothing to look at any more
        groupRepository.observeGroup(groupId)
            .onEach { group -> if (group == null && currentState.group != null) close() }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            refreshAll(groupId)
            updateState { copy(isLoading = false) }
            // Opened from an old notice, of a group that is not theirs any more
            if (groupRepository.observeGroup(groupId).first() == null) close()
        }
    }

    private fun close() {
        if (isClosed) return
        isClosed = true
        sendEffect(ProjectUiEffect.NavigateBack)
    }

    private fun applyDetail(detail: GroupDetail) {
        if (serverBalance != null && detail.balances != correctedFrom) {
            serverBalance = null
            viewModelScope.launch { verifyBalance(detail.group.id) }
        }
        val server = serverBalance
        updateState {
            copy(
                isLoading = false,
                settlements = detail.settlements,
                group = detail.group,
                expenses = detail.expenses,
                totalSpentCents = detail.totalSpentCents,
                balances = server?.balances ?: detail.balances,
                transfers = transfersLeft(server?.balances ?: detail.balances, detail.settlements)
            )
        }
    }

    private suspend fun refreshAll(groupId: String) {
        groupRepository.refreshGroup(groupId)
        verifyBalance(groupId)
        refreshRecurring(groupId)
    }

    // Without a connection the last known ones stay on screen
    private suspend fun refreshRecurring(groupId: String) {
        val result = groupRepository.fetchRecurring(groupId)
        if (result is DiviResult.Success) updateState { copy(recurring = result.data) }
    }

    private fun stopRecurring() {
        val expense = currentState.recurringToStop ?: return
        updateState { copy(recurringToStop = null) }
        viewModelScope.launch {
            when (val result = groupRepository.stopRecurring(expense.id)) {
                is DiviResult.Success -> {
                    updateState { copy(recurring = recurring.filter { it.id != expense.id }) }
                    sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(Res.string.recurring_stopped)))
                }
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun remind(memberId: String) {
        if (currentState.isReminding) return
        updateState { copy(isReminding = true) }
        viewModelScope.launch {
            val result = groupRepository.remind(currentState.groupId, memberId)
            // The sheet would cover the answer
            updateState { copy(isReminding = false, selectedTransfer = null) }
            when (result) {
                is DiviResult.Success -> sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(Res.string.remind_sent)))
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    // The device computes the balance on its own; the server's one is only used when they differ
    private suspend fun verifyBalance(groupId: String, isSecondLook: Boolean = false) {
        // The server does not know yet what is waiting here: its numbers would bring back a debt just paid. It is checked
        // when nothing is left to send
        if (syncRepository.observeStatus().first().pending > 0) {
            serverBalance = null
            checkWhenSent = true
            return
        }
        checkWhenSent = false
        updateState { copy(balanceStatus = BalanceStatus.CHECKING) }
        val local = observeGroupDetail(groupId).first()

        when (val result = groupRepository.fetchBalance(groupId)) {
            is DiviResult.Success -> {
                val server = result.data
                if (sameBalances(local.balances, server.balances)) {
                    serverBalance = null
                    updateState { copy(balanceStatus = BalanceStatus.VERIFIED) }
                } else {
                    if (syncRepository.observeStatus().first().pending > 0) {
                        checkWhenSent = true
                        return
                    }
                    // Something is missing here, or somebody has just added it: everything is brought again before saying so
                    if (!isSecondLook) {
                        groupRepository.refreshGroup(groupId, evenIfSame = true)
                        return verifyBalance(groupId, isSecondLook = true)
                    }
                    serverBalance = server
                    correctedFrom = local.balances
                    updateState {
                        copy(balances = server.balances, transfers = transfersLeft(server.balances, settlements), balanceStatus = BalanceStatus.CORRECTED)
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
        val cents = pending.cents ?: return
        val transfer = pending.transfer
        val groupId = currentState.groupId

        // The other person may have registered it while this one was deciding: paid twice, the debt would turn round
        val owed = currentState.transfers.firstOrNull { it.fromMemberId == transfer.fromMemberId && it.toMemberId == transfer.toMemberId }
        if (owed == null || owed.amountCents < cents) {
            updateState { copy(pendingSettlement = owed?.let { PendingSettlement(it, pending.kind, it.amountCents.formatCents()) }) }
            sendEffect(ProjectUiEffect.ShowError(UiText.Resource(Res.string.settlement_debt_changed)))
            return
        }

        updateState { copy(isRegisteringSettlement = true) }
        viewModelScope.launch {
            val result = settlementRepository.createSettlement(
                NewSettlement(
                    groupId = groupId,
                    payerId = transfer.fromMemberId,
                    receiverId = transfer.toMemberId,
                    amountCents = cents,
                    method = if (pending.kind == SettlementKind.WAIVED) SettlementMethod.WAIVED else SettlementMethod.PAID
                )
            )
            updateState { copy(isRegisteringSettlement = false, pendingSettlement = null) }

            when (result) {
                is DiviResult.Success -> {
                    serverBalance = null
                    sendEffect(ProjectUiEffect.ShowSuccess(result.data.inWords(Res.string.settlement_registered)))
                    verifyBalance(groupId)
                }
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun PaymentOutcome.inWords(usual: StringResource) = UiText.Resource(
        when (this) {
            PaymentOutcome.NOTED -> usual
            PaymentOutcome.TO_CONFIRM -> Res.string.settlement_to_confirm
            PaymentOutcome.ACCOUNT_CLOSED -> Res.string.settlement_account_closed
        }
    )

    private fun confirmPayment(payment: Settlement) {
        if (currentState.confirmingId != null) return
        updateState { copy(confirmingId = payment.id) }
        viewModelScope.launch {
            serverBalance = null
            val result = settlementRepository.confirmSettlement(payment.id)
            updateState { copy(confirmingId = null) }
            when (result) {
                is DiviResult.Success -> sendEffect(ProjectUiEffect.ShowSuccess(result.data.inWords(Res.string.settlement_confirmed)))
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun openExpense(expenseId: String) {
        updateState { copy(openExpenseId = expenseId, story = Asked(), openReceipt = null) }
        viewModelScope.launch {
            val receipt = expenseRepository.getPendingReceipt(expenseId)
            updateState { if (openExpenseId == expenseId) copy(openReceipt = receipt) else this }
        }
        if (currentState.hasServerAccount) viewModelScope.launch {
            val story = activityRepository.getStory(currentState.groupId, expenseId).asked()
            updateState { if (openExpenseId == expenseId) copy(story = story) else this }
        }
    }

    private fun <T> DiviResult<T>.asked(): Asked<T> = when (this) {
        is DiviResult.Success -> Asked(value = data)
        is DiviResult.Error -> Asked(error = error.toUiText())
    }

    private fun deleteExpense() {
        val expense = currentState.expenseToDelete ?: return
        updateState { copy(expenseToDelete = null) }
        viewModelScope.launch {
            serverBalance = null
            when (val result = expenseRepository.deleteExpense(expense.id)) {
                is DiviResult.Success -> sendEffect(
                    ProjectUiEffect.ShowSuccess(UiText.Resource(if (currentState.hasServerAccount && expense.syncState == SyncState.SYNCED) Res.string.expense_deleted_can_return else Res.string.expense_deleted))
                )
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun saveLook() {
        val look = currentState.edited?.takeIf { it.name.isNotBlank() } ?: return
        updateState { copy(edited = null) }
        viewModelScope.launch {
            when (val result = groupRepository.updateGroup(currentState.groupId, look.name.trim(), look.icon)) {
                is DiviResult.Success -> sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(Res.string.group_saved)))
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun saveWeights() {
        val weights = currentState.writtenWeights ?: return
        updateState { copy(weightDrafts = null) }
        viewModelScope.launch {
            when (val result = groupRepository.setWeights(currentState.groupId, weights)) {
                is DiviResult.Success -> sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(Res.string.usual_split_saved)))
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun lookAtDeleted() {
        updateState { copy(showMore = false, deleted = Asked()) }
        viewModelScope.launch {
            val answer = expenseRepository.getDeleted(currentState.groupId).asked()
            updateState { if (deleted != null) copy(deleted = answer) else this }
        }
    }

    private fun restore(expense: Expense) {
        if (currentState.restoringId != null) return
        updateState { copy(restoringId = expense.id) }
        viewModelScope.launch {
            val result = expenseRepository.restore(expense)
            updateState { copy(restoringId = null, deleted = null) }
            when (result) {
                is DiviResult.Success -> {
                    sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(Res.string.expense_restored)))
                    verifyBalance(expense.groupId)
                }
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun toggleArchived() {
        val group = currentState.group ?: return
        updateState { copy(showMore = false) }
        viewModelScope.launch {
            groupRepository.setArchived(group.id, !group.isArchived)
            sendEffect(ProjectUiEffect.ShowSuccess(UiText.Resource(if (group.isArchived) Res.string.group_unarchived else Res.string.group_archived)))
        }
    }

    private fun undoSettlement() {
        val settlement = currentState.settlementToUndo ?: return
        updateState { copy(settlementToUndo = null) }
        viewModelScope.launch {
            serverBalance = null
            when (val result = settlementRepository.deleteSettlement(settlement.id)) {
                is DiviResult.Success -> sendEffect(
                    ProjectUiEffect.ShowSuccess(UiText.Resource(if (settlement.isPending) Res.string.settlement_not_counted else Res.string.settlement_undone))
                )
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
        updateState { copy(showInvitation = true, invitation = null, invitationMaxUses = USUAL_INVITATION_USES, isChoosingUses = false) }
        // One that has already been sent goes on being good: another one would replace it
        viewModelScope.launch {
            val current = (groupRepository.getInvitation(currentState.groupId) as? DiviResult.Success)?.data
            if (current != null && current.uses < current.maxUses) updateState { copy(invitation = current) } else createInvitation()
        }
    }

    private fun createInvitation() {
        val maxUses = currentState.invitationMaxUses ?: return
        if (currentState.isCreatingInvitation) return
        updateState { copy(isCreatingInvitation = true) }
        viewModelScope.launch {
            val result = groupRepository.createInvitation(currentState.groupId, maxUses)
            updateState { copy(isCreatingInvitation = false) }
            when (result) {
                is DiviResult.Success -> updateState { copy(invitation = result.data, isChoosingUses = false) }
                // Behind the window the notice would not be seen
                is DiviResult.Error -> {
                    updateState { copy(showInvitation = false) }
                    sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
                }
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
                is DiviResult.Success -> close()
                is DiviResult.Error -> sendEffect(ProjectUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }
}
