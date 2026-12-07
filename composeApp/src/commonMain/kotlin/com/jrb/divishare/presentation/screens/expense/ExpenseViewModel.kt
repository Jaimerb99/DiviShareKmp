package com.jrb.divishare.presentation.screens.expense

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DEFAULT_EXPENSE_CATEGORY
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.model.NewSplit
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.formatPercentage
import com.jrb.divishare.utils.splitCentsEqually
import com.jrb.divishare.utils.toCentsOrNull
import com.jrb.divishare.utils.toPercentageOrNull
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.expense_error_amount
import divishare.composeapp.generated.resources.expense_error_name
import divishare.composeapp.generated.resources.expense_error_participants
import divishare.composeapp.generated.resources.expense_error_payer
import divishare.composeapp.generated.resources.expense_error_percentages
import divishare.composeapp.generated.resources.expense_error_shares
import org.jetbrains.compose.resources.StringResource
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private const val FULL_PERCENTAGE = 100.0

class ExpenseViewModel(
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository,
    private val userRepository: UserRepository
) : BaseViewModel<ExpenseUiState, ExpenseUiIntent, ExpenseUiEffect>() {

    override val initialState = ExpenseUiState()

    // The category and the receipt are kept as they were when the expense is edited
    private var loadedExpense: Expense? = null

    override fun reduce(intent: ExpenseUiIntent) {
        when (intent) {
            is ExpenseUiIntent.LoadExpense -> load(intent.groupId, intent.expenseId)
            is ExpenseUiIntent.NameChanged -> updateState { copy(expenseName = intent.name) }
            is ExpenseUiIntent.AmountChanged -> {
                updateState { copy(totalAmount = intent.amount) }
                refreshShares()
            }
            is ExpenseUiIntent.ToggleShareEqually -> {
                updateState { copy(isShareEqually = !isShareEqually) }
                refreshShares()
            }
            is ExpenseUiIntent.PayerChanged -> if (!currentState.isEditing) updateState { copy(payerId = intent.memberId) }
            is ExpenseUiIntent.ToggleParticipant -> {
                changeParticipant(intent.memberId) { copy(isSelected = !isSelected) }
                refreshShares()
            }
            is ExpenseUiIntent.ParticipantPercentageChanged -> changePercentage(intent.memberId, intent.percentage)
            is ExpenseUiIntent.ParticipantAmountChanged -> changeAmount(intent.memberId, intent.amount)
            is ExpenseUiIntent.ClickSave -> save()
            is ExpenseUiIntent.ClickCancel -> sendEffect(ExpenseUiEffect.NavigateBack)
            is ExpenseUiIntent.ClickDelete ->
                if (currentState.isEditing) updateState { copy(showDeleteConfirmation = true) } else sendEffect(ExpenseUiEffect.NavigateBack)
            is ExpenseUiIntent.DismissDelete -> updateState { copy(showDeleteConfirmation = false) }
            is ExpenseUiIntent.ConfirmDelete -> delete()
        }
    }

    private fun load(groupId: String, expenseId: String?) {
        if (groupId.isBlank()) return
        updateState { copy(isLoading = true, groupId = groupId, expenseId = expenseId) }

        viewModelScope.launch {
            val group = groupRepository.observeGroup(groupId).filterNotNull().first()
            val expense = expenseId?.let { expenseRepository.getExpense(it) }
            loadedExpense = expense

            if (expense == null) {
                val profile = userRepository.observeProfile().first()
                val me = profile?.let { group.memberOf(it.id) }
                updateState {
                    copy(
                        isLoading = false,
                        currency = group.currency,
                        payerId = (me ?: group.members.firstOrNull())?.id,
                        participants = group.members.map { ExpenseParticipantState(it, isSelected = !it.hasLeft) }
                    )
                }
            } else {
                updateState { fillFrom(expense, group) }
            }
        }
    }

    private fun ExpenseUiState.fillFrom(expense: Expense, group: Group): ExpenseUiState {
        val splitsByMember = expense.splits.associateBy { it.owedById }
        val participants = group.members.map { member ->
            val split = splitsByMember[member.id]
            ExpenseParticipantState(
                member = member,
                isSelected = split != null,
                percentage = split?.let { formatPercentage(it.percentage) }.orEmpty(),
                amount = split?.amountCents?.formatCents().orEmpty()
            )
        }
        val equalShares = splitCentsEqually(expense.amountCents, expense.splits.size)
        val isEqual = expense.splits.map { it.amountCents }.sorted() == equalShares.sorted()
        return copy(
            isLoading = false,
            currency = group.currency,
            expenseName = expense.description,
            totalAmount = expense.amountCents.formatCents(),
            isShareEqually = isEqual,
            payerId = expense.paidById,
            participants = participants
        )
    }

    private fun changeParticipant(memberId: String, change: ExpenseParticipantState.() -> ExpenseParticipantState) {
        updateState { copy(participants = participants.map { if (it.member.id == memberId) it.change() else it }) }
    }

    private fun totalCents(): Long = currentState.totalAmount.toCentsOrNull() ?: 0L

    // Equal shares: the cents that do not divide go to the first participants, so the sum is always exact
    private fun refreshShares() {
        if (!currentState.isShareEqually) return
        val total = totalCents()
        val selected = currentState.participants.filter { it.isSelected }
        val shares = splitCentsEqually(total, selected.size)
        val sharesByMember = selected.map { it.member.id }.zip(shares).toMap()

        updateState {
            copy(
                participants = participants.map { participant ->
                    val cents = sharesByMember[participant.member.id]
                    if (cents == null || total == 0L) {
                        participant.copy(amount = "", percentage = "")
                    } else {
                        participant.copy(amount = cents.formatCents(), percentage = formatPercentage(cents * FULL_PERCENTAGE / total))
                    }
                }
            )
        }
    }

    private fun changePercentage(memberId: String, text: String) {
        val total = totalCents()
        val percentage = text.toPercentageOrNull()
        changeParticipant(memberId) {
            val cents = if (percentage != null && total > 0) (total * percentage / FULL_PERCENTAGE).roundToLong() else null
            copy(percentage = text, amount = cents?.formatCents() ?: amount)
        }
    }

    private fun changeAmount(memberId: String, text: String) {
        val total = totalCents()
        val cents = text.toCentsOrNull()
        changeParticipant(memberId) {
            copy(
                amount = text,
                percentage = if (cents != null && total > 0) formatPercentage(cents * FULL_PERCENTAGE / total) else percentage
            )
        }
    }

    // Null when something is missing or the shares do not add up to the total
    private fun buildSplits(total: Long): List<NewSplit>? {
        val selected = currentState.participants.filter { it.isSelected }
        if (selected.isEmpty()) return null
        val amounts = selected.map { it.amount.toCentsOrNull() ?: return null }
        if (amounts.sum() != total) return null
        return selected.zip(amounts).map { (participant, cents) ->
            NewSplit(participant.member.id, cents, cents * FULL_PERCENTAGE / total)
        }
    }

    private fun validationError(name: String, total: Long): StringResource? {
        val state = currentState
        val selected = state.participants.filter { it.isSelected }
        return when {
            name.isBlank() -> Res.string.expense_error_name
            total <= 0 -> Res.string.expense_error_amount
            state.payerId == null -> Res.string.expense_error_payer
            selected.isEmpty() -> Res.string.expense_error_participants
            buildSplits(total) == null ->
                if (state.isShareEqually) Res.string.expense_error_shares else Res.string.expense_error_percentages
            else -> null
        }
    }

    private fun save() {
        val state = currentState
        if (state.isSaving) return

        val name = state.expenseName.trim()
        val total = totalCents()
        validationError(name, total)?.let {
            sendEffect(ExpenseUiEffect.ShowError(UiText.Resource(it)))
            return
        }
        val splits = buildSplits(total) ?: return
        val payerId = state.payerId ?: return

        updateState { copy(isSaving = true) }
        viewModelScope.launch {
            val expenseId = state.expenseId
            val result = if (expenseId == null) {
                expenseRepository.createExpense(
                    NewExpense(state.groupId, payerId, name, total, DEFAULT_EXPENSE_CATEGORY, splits)
                )
            } else {
                expenseRepository.updateExpense(
                    expenseId,
                    state.groupId,
                    ExpenseChanges(
                        description = name,
                        amountCents = total,
                        category = loadedExpense?.category ?: DEFAULT_EXPENSE_CATEGORY,
                        splits = splits,
                        receiptUrl = loadedExpense?.receiptUrl
                    )
                )
            }
            finish(result)
        }
    }

    private fun delete() {
        val expenseId = currentState.expenseId ?: return
        if (currentState.isSaving) return
        updateState { copy(isSaving = true, showDeleteConfirmation = false) }
        viewModelScope.launch { finish(expenseRepository.deleteExpense(expenseId)) }
    }

    private fun finish(result: DiviResult<Unit>) {
        updateState { copy(isSaving = false) }
        when (result) {
            is DiviResult.Success -> sendEffect(ExpenseUiEffect.NavigateBack)
            is DiviResult.Error -> sendEffect(ExpenseUiEffect.ShowError(result.error.toUiText()))
        }
    }
}
