package com.jrb.divishare.presentation.screens.project

import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.common.BaseContract

data class ProjectUiState(
    val isLoading: Boolean = true,
    val projectId: Int = -1,
    val projectName: String = "",
    val expenses: List<Expense> = emptyList(),
    val participants: List<Profile> = emptyList()
) : BaseContract.UiState

sealed class ProjectUiIntent : BaseContract.UiIntent {
    data class LoadProject(val projectId: Int) : ProjectUiIntent()
    data object ClickBack : ProjectUiIntent()
    data object ClickCreateExpense : ProjectUiIntent()
    data class ClickExpense(val expenseId: Int) : ProjectUiIntent()
}

sealed class ProjectUiEffect : BaseContract.UiEffect {
    data object NavigateBack : ProjectUiEffect()
    data class NavigateToNewExpense(val projectId: Int) : ProjectUiEffect()
    data class NavigateToExpenseDetail(val expenseId: Int) : ProjectUiEffect()
}