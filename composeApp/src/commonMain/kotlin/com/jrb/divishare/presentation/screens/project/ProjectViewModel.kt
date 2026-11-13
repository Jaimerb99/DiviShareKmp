package com.jrb.divishare.presentation.screens.project

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import kotlinx.coroutines.launch

class ProjectViewModel(
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository
) : BaseViewModel<ProjectUiState, ProjectUiIntent, ProjectUiEffect>() {

    override val initialState = ProjectUiState()

    override fun reduce(intent: ProjectUiIntent) {
        when (intent) {
            is ProjectUiIntent.LoadProject -> fetchProjectDetails(intent.projectId)
            is ProjectUiIntent.ClickBack -> sendEffect(ProjectUiEffect.NavigateBack)
            is ProjectUiIntent.ClickCreateExpense -> sendEffect(ProjectUiEffect.NavigateToNewExpense(currentState.projectId))
            is ProjectUiIntent.ClickExpense -> sendEffect(ProjectUiEffect.NavigateToExpenseDetail(intent.expenseId))
        }
    }

    private fun fetchProjectDetails(projectId: Int) {
        viewModelScope.launch {
            updateState { copy(isLoading = true, projectId = projectId) }

            val projectName = when (val result = groupRepository.getGroupById(projectId)) {
                is DiviResult.Success -> result.data.name
                else -> "Proyecto Desconocido"
            }

            val expenses = when (val result = expenseRepository.getExpensesForGroup(projectId)) {
                is DiviResult.Success -> result.data
                else -> emptyList()
            }

            val participants = when (val result = groupRepository.getGroupMembers(projectId)) {
                is DiviResult.Success -> result.data
                else -> emptyList()
            }

            updateState {
                copy(
                    isLoading = false,
                    projectName = projectName,
                    expenses = expenses,
                    participants = participants
                )
            }
        }
    }
}