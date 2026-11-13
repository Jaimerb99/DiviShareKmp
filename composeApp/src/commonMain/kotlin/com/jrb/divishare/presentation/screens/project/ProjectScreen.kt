package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.component.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProjectScreen(
    projectId: Int,
    viewModel: ProjectViewModel = koinViewModel(),
    onNavigateToNewExpense: (Int) -> Unit,
    onNavigateToExpenseDetail: (Int) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()

    LaunchedEffect(projectId) {
        viewModel.sendIntent(ProjectUiIntent.LoadProject(projectId))
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ProjectUiEffect.NavigateToNewExpense -> onNavigateToNewExpense(effect.projectId)
                is ProjectUiEffect.NavigateToExpenseDetail -> onNavigateToExpenseDetail(effect.expenseId)
                else -> {}
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        ProjectBadge(title = state.projectName)
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    items(state.expenses) { expense ->
                        ExpenseItem(
                            expenseName = expense.description,
                            onClick = { viewModel.sendIntent(ProjectUiIntent.ClickExpense(expense.id)) }
                        )
                    }

                    item {
                        ExpenseActionItem(
                            title = "Create New",
                            onClick = { viewModel.sendIntent(ProjectUiIntent.ClickCreateExpense) }
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    UsersSectionHeader(
                        title = "Users",
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(state.participants) { profile ->
                            UserCard(profile = profile)
                        }
                    }
                }
            }
        }
    }
}