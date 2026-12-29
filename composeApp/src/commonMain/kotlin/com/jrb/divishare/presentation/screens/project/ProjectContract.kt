package com.jrb.divishare.presentation.screens.project

import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Invitation
import com.jrb.divishare.domain.model.MAX_INVITATION_USES
import com.jrb.divishare.domain.model.RecurringExpense
import com.jrb.divishare.domain.model.SettledAccount
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.SettlementMethod
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.domain.model.matching
import com.jrb.divishare.domain.model.settledAccountsOf
import com.jrb.divishare.domain.model.shareOf
import com.jrb.divishare.domain.model.shownCategory
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.EmailSearch
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.screens.newproject.ContactsStatus
import com.jrb.divishare.presentation.screens.newproject.SelectableContact
import com.jrb.divishare.utils.toCentsOrNull
import com.jrb.divishare.utils.toDecimalOrNull

/** OFFLINE: the server cannot be reached. PENDING: changes made here are not on the server yet. */
enum class BalanceStatus { CHECKING, VERIFIED, CORRECTED, OFFLINE, PENDING }

enum class SettlementKind { PAID, WAIVED }

// A payment waiting for the user's confirmation
// [amount] is what is written: it may be only a part of the debt
data class PendingSettlement(val transfer: Transfer, val kind: SettlementKind, val amount: String) {
    val cents: Long? get() = amount.toCentsOrNull()?.takeIf { it in 1..transfer.amountCents }
}

/** How a group looks in the list: what can be changed of it. */
data class GroupLook(val name: String, val icon: String)

/** What the server has to say and may take a while: null in [value] until it does. */
data class Asked<T>(val value: T? = null, val error: UiText? = null)

// With more than these, the rest is only shown when it is asked for
internal const val TRANSFERS_SHOWN = 3
internal const val PAYMENTS_SHOWN = 2
internal const val ACCOUNTS_SHOWN = 3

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
    val settlements: List<Settlement> = emptyList(),
    val totalSpentCents: Long = 0L,
    // Member id -> cents. Positive: the member is owed money.
    val balances: Map<String, Long> = emptyMap(),
    val transfers: List<Transfer> = emptyList(),
    val balanceStatus: BalanceStatus = BalanceStatus.CHECKING,
    // Changes made on this device that the server does not have yet
    val pendingChanges: Int = 0,
    // What the server adds again by itself; it is only known with a connection
    val recurring: List<RecurringExpense> = emptyList(),
    val recurringToStop: RecurringExpense? = null,
    val expenseQuery: String = "",
    val expenseCategory: ExpenseCategory? = null,
    val showStats: Boolean = false,
    val isReminding: Boolean = false,
    // The debt whose detail is open
    val selectedTransfer: Transfer? = null,
    val pendingSettlement: PendingSettlement? = null,
    val isRegisteringSettlement: Boolean = false,
    // A payment registered by mistake, waiting for the confirmation to take it back
    val settlementToUndo: Settlement? = null,
    val showInvitation: Boolean = false,
    val invitation: Invitation? = null,
    // How many people can join; the usual, so that most only have to press the button
    val invitationMaxUses: Int? = USUAL_INVITATION_USES,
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
    val isLeaving: Boolean = false,
    // The card of the member the creator is about to remove: it shakes and offers the cross
    val selectedMemberId: String? = null,
    val memberShakeTrigger: Int = 0,
    val showRemoveMemberConfirmation: Boolean = false,
    val isRemovingMember: Boolean = false,
    // The account is on the server: only then there is a history and something to bring back
    val hasServerAccount: Boolean = false,
    // The expense that is being looked at, what has happened to it and its picture when it is still only here
    val openExpenseId: String? = null,
    val story: Asked<List<ActivityEntry>> = Asked(),
    val openReceipt: ByteArray? = null,
    val showReceipt: Boolean = false,
    val expenseToDelete: Expense? = null,
    val showMore: Boolean = false,
    // The name and the icon while they are being changed
    val edited: GroupLook? = null,
    // The parts of the usual split as they are being written, by member. Null while they are not being changed
    val weightDrafts: Map<String, String>? = null,
    // What has been deleted, while it is being looked at
    val deleted: Asked<List<Expense>>? = null,
    val restoringId: String? = null,
    val showAllTransfers: Boolean = false,
    val showAllPayments: Boolean = false,
    val showAllAccounts: Boolean = false,
    // The finished account that is being looked at, by its date
    val openAccount: Long? = null,
    // The payment whose answer is on its way
    val confirmingId: String? = null,
    val isChoosingUses: Boolean = false
) : BaseContract.UiState {
    val ownMemberId: String? get() = currentUserId?.let { group?.memberOf(it)?.id }

    /** What this person is owed (positive) or owes (negative) in the group. */
    val ownBalanceCents: Long get() = balances[ownMemberId] ?: 0L
    val ownShareCents: Long get() = expenses.sumOf { it.shareOf(ownMemberId) }

    /** The debts of this person go first: they are the ones they came to look at. */
    val orderedTransfers: List<Transfer> get() = transfers.sortedByDescending { it.fromMemberId == ownMemberId || it.toMemberId == ownMemberId }
    val openExpense: Expense? get() = expenses.firstOrNull { it.id == openExpenseId }

    /** The usual split can be saved: everything is a number and somebody has a part. */
    val writtenWeights: Map<String, Double>?
        get() {
            val written = weightDrafts?.mapValues { it.value.toDecimalOrNull()?.takeIf { weight -> weight in 0.0..MAX_WEIGHT } ?: return null } ?: return null
            return written.takeIf { weights -> weights.values.any { it > 0 } }
        }

    /** Without the ones taken off the list for being paid. */
    val listedExpenses: List<Expense> get() = expenses.filter { !it.isArchived }

    /** Said to be paid, but whoever receives it has not confirmed it yet. Those of this person go first. */
    val pendingPayments: List<Settlement> get() = settlements.filter { it.isPending }.sortedByDescending { canConfirm(it) }
    val openPayments: List<Settlement> get() = settlements.filter { !it.isPending && it.closedAt == null }
    val settledAccounts: List<SettledAccount> get() = settledAccountsOf(expenses, settlements)
    val shownAccount: SettledAccount? get() = openAccount?.let { open -> settledAccounts.firstOrNull { it.closedAt == open } }

    /** Whether this person wants to confirm the payments made to them. */
    val reviewsPayments: Boolean get() = group?.members?.firstOrNull { it.id == ownMemberId }?.reviewsPayments == true
    val expenseCategories: List<ExpenseCategory> get() = listedExpenses.map { it.shownCategory }.distinct().sorted()
    val foundExpenses: List<Expense>
        get() {
            // Few expenses have no search: what was typed before does not go on hiding any
            // What is finished is in its account, unless it is being looked for
            val isSearching = listedExpenses.size >= SEARCH_FROM && (expenseQuery.isNotBlank() || expenseCategory != null)
            if (!isSearching) return listedExpenses.filter { !it.isClosed }
            val names = group?.members.orEmpty().associate { it.id to it.displayName }
            return listedExpenses.matching(expenseQuery, expenseCategory?.takeIf { it in expenseCategories }) { names[it].orEmpty() }
        }

    /** The debts of others to this person, who are the ones that can be reminded. */
    fun canRemind(transfer: Transfer): Boolean = currentUserId != null && group?.memberOf(currentUserId)?.id == transfer.toMemberId

    // Only who created the group sends people away
    val canRemoveMembers: Boolean get() = currentUserId != null && group?.createdById == currentUserId
    val selectedMember: GroupMember? get() = group?.members?.firstOrNull { it.id == selectedMemberId }

    /** Only who receives it, or who acts for them, says that the money has arrived. */
    fun canConfirm(payment: Settlement): Boolean =
        payment.isPending && group?.canWaive(Transfer(payment.payerId, payment.receiverId, payment.amountCents), currentUserId) == true

    /** The same people who could register it. */
    fun canUndo(settlement: Settlement): Boolean {
        val transfer = Transfer(settlement.payerId, settlement.receiverId, settlement.amountCents)
        val isWaived = settlement.method == SettlementMethod.WAIVED
        return group?.let { if (isWaived) it.canWaive(transfer, currentUserId) else it.canMarkPaid(transfer, currentUserId) } == true
    }

    val isLastRegisteredMember: Boolean get() = group?.isLastRegisteredMember(currentUserId) == true

    /** A balance checked before the last changes were made here says nothing about them, so it is not shown as checked. */
    val shownBalanceStatus: BalanceStatus
        get() = when {
            balanceStatus == BalanceStatus.OFFLINE -> BalanceStatus.OFFLINE
            pendingChanges > 0 -> BalanceStatus.PENDING
            else -> balanceStatus
        }
}

sealed class ProjectUiIntent : BaseContract.UiIntent {
    data class LoadProject(val groupId: String) : ProjectUiIntent()
    data object ClickBack : ProjectUiIntent()
    data object ClickCreateExpense : ProjectUiIntent()
    data class ClickExpense(val expenseId: String) : ProjectUiIntent()
    data object DismissExpense : ProjectUiIntent()
    data object EditExpense : ProjectUiIntent()
    data object ClickReceipt : ProjectUiIntent()
    data object DismissReceipt : ProjectUiIntent()
    data object ClickDeleteExpense : ProjectUiIntent()
    data object ConfirmDeleteExpense : ProjectUiIntent()
    data object DismissDeleteExpense : ProjectUiIntent()

    data object ClickMore : ProjectUiIntent()
    data object DismissMore : ProjectUiIntent()
    data object ClickEdit : ProjectUiIntent()
    data class EditChanged(val look: GroupLook) : ProjectUiIntent()
    data object SaveEdit : ProjectUiIntent()
    data object DismissEdit : ProjectUiIntent()
    data object ClickUsualSplit : ProjectUiIntent()
    data class WeightChanged(val memberId: String, val weight: String) : ProjectUiIntent()
    data object ResetWeights : ProjectUiIntent()
    data object SaveWeights : ProjectUiIntent()
    data object DismissUsualSplit : ProjectUiIntent()
    data object ClickDeleted : ProjectUiIntent()
    data class RestoreExpense(val expense: Expense) : ProjectUiIntent()
    data object DismissDeleted : ProjectUiIntent()
    data object ToggleArchived : ProjectUiIntent()
    data object ToggleAllTransfers : ProjectUiIntent()
    data object ToggleAllPayments : ProjectUiIntent()
    data class ClickSettle(val transfer: Transfer, val kind: SettlementKind) : ProjectUiIntent()
    data class SettlementAmountChanged(val amount: String) : ProjectUiIntent()
    data object ConfirmSettlement : ProjectUiIntent()
    data object DismissSettlement : ProjectUiIntent()
    data class ClickUndoSettlement(val settlement: Settlement) : ProjectUiIntent()
    data object ConfirmUndoSettlement : ProjectUiIntent()
    data object DismissUndoSettlement : ProjectUiIntent()
    data class ConfirmPayment(val payment: Settlement) : ProjectUiIntent()
    data class SetReviewsPayments(val reviews: Boolean) : ProjectUiIntent()
    data class ClickAccount(val closedAt: Long) : ProjectUiIntent()
    data object DismissAccount : ProjectUiIntent()
    data object ToggleAllAccounts : ProjectUiIntent()
    data class ExpenseQueryChanged(val query: String) : ProjectUiIntent()
    data class ExpenseCategoryChanged(val category: ExpenseCategory?) : ProjectUiIntent()
    data object ClickStats : ProjectUiIntent()
    data object DismissStats : ProjectUiIntent()
    data class ClickRemind(val memberId: String) : ProjectUiIntent()
    data class ClickStopRecurring(val expense: RecurringExpense) : ProjectUiIntent()
    data object ConfirmStopRecurring : ProjectUiIntent()
    data object DismissStopRecurring : ProjectUiIntent()
    data object ClickActivity : ProjectUiIntent()
    data object ClickBalanceStatus : ProjectUiIntent()
    data object ClickInvite : ProjectUiIntent()
    data object ClickAddMember : ProjectUiIntent()
    data class ClickMember(val memberId: String) : ProjectUiIntent()
    data object ClickRemoveMember : ProjectUiIntent()
    data object DismissRemoveMember : ProjectUiIntent()
    data object ConfirmRemoveMember : ProjectUiIntent()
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
    data object ClickInvitationUses : ProjectUiIntent()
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
    data class ShowInfo(val message: UiText) : ProjectUiEffect()
}

// As in the server
private const val MAX_WEIGHT = 1000.0

internal const val USUAL_INVITATION_USES = 5
internal val INVITATION_USES_RANGE = 1..MAX_INVITATION_USES
