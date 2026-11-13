package com.jrb.divishare.presentation.screens.expense

import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.common.BaseContract

data class ExpenseParticipantState(
    val profile: Profile,
    val isSelected: Boolean = true,
    val percentage: String = "",
    val amount: String = ""
)

data class ExpenseUiState(
    val isLoading: Boolean = true,
    val expenseName: String = "",
    val totalAmount: String = "",
    val isShareEqually: Boolean = true,
    val participants: List<ExpenseParticipantState> = emptyList()
) : BaseContract.UiState

sealed class ExpenseUiIntent : BaseContract.UiIntent {
    data class LoadExpense(val groupId: Int, val expenseId: Int?) : ExpenseUiIntent()
    data class NameChanged(val name: String) : ExpenseUiIntent()
    data class AmountChanged(val amount: String) : ExpenseUiIntent()
    data object ToggleShareEqually : ExpenseUiIntent()
    data class ToggleParticipant(val profileId: String) : ExpenseUiIntent()
    data class ParticipantPercentageChanged(val profileId: String, val percentage: String) : ExpenseUiIntent()
    data class ParticipantAmountChanged(val profileId: String, val amount: String) : ExpenseUiIntent()

    data object ClickSave : ExpenseUiIntent()
    data object ClickCancel : ExpenseUiIntent()
    data object ClickDelete : ExpenseUiIntent()
}

sealed class ExpenseUiEffect : BaseContract.UiEffect {
    data object NavigateBack : ExpenseUiEffect()
}