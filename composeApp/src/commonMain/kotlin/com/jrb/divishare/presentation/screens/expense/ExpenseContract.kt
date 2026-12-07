package com.jrb.divishare.presentation.screens.expense

import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class ExpenseParticipantState(
    val member: GroupMember,
    val isSelected: Boolean = true,
    val percentage: String = "",
    val amount: String = ""
)

data class ExpenseUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val groupId: String = "",
    // Currency of the group: every amount of the expense is in it
    val currency: String = DEFAULT_CURRENCY,
    val expenseId: String? = null,
    val expenseName: String = "",
    val totalAmount: String = "",
    val isShareEqually: Boolean = true,
    val payerId: String? = null,
    val participants: List<ExpenseParticipantState> = emptyList(),
    val showDeleteConfirmation: Boolean = false
) : BaseContract.UiState {
    val isEditing: Boolean get() = expenseId != null
}

sealed class ExpenseUiIntent : BaseContract.UiIntent {
    data class LoadExpense(val groupId: String, val expenseId: String?) : ExpenseUiIntent()
    data class NameChanged(val name: String) : ExpenseUiIntent()
    data class AmountChanged(val amount: String) : ExpenseUiIntent()
    data object ToggleShareEqually : ExpenseUiIntent()
    data class PayerChanged(val memberId: String) : ExpenseUiIntent()
    data class ToggleParticipant(val memberId: String) : ExpenseUiIntent()
    data class ParticipantPercentageChanged(val memberId: String, val percentage: String) : ExpenseUiIntent()
    data class ParticipantAmountChanged(val memberId: String, val amount: String) : ExpenseUiIntent()

    data object ClickSave : ExpenseUiIntent()
    data object ClickCancel : ExpenseUiIntent()
    data object ClickDelete : ExpenseUiIntent()
    data object ConfirmDelete : ExpenseUiIntent()
    data object DismissDelete : ExpenseUiIntent()
}

sealed class ExpenseUiEffect : BaseContract.UiEffect {
    data object NavigateBack : ExpenseUiEffect()
    data class ShowError(val message: UiText) : ExpenseUiEffect()
}
