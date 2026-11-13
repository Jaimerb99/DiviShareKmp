package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.component.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExpenseScreen(
    groupId: Int,
    expenseId: Int? = null,
    viewModel: ExpenseViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()

    LaunchedEffect(groupId, expenseId) {
        viewModel.sendIntent(ExpenseUiIntent.LoadExpense(groupId, expenseId))
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ExpenseUiEffect.NavigateBack -> onBack()
            }
        }
    }

    ExpenseContent(
        state = state,
        onIntent = { viewModel.sendIntent(it) }
    )
}

@Composable
fun ExpenseContent(
    state: ExpenseUiState,
    onIntent: (ExpenseUiIntent) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        ExpenseNameField(
                            value = state.expenseName,
                            onValueChange = { onIntent(ExpenseUiIntent.NameChanged(it)) }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AmountInputBlock(
                                amount = state.totalAmount,
                                onAmountChange = { onIntent(ExpenseUiIntent.AmountChanged(it)) },
                                modifier = Modifier.weight(1f)
                            )
                            ShareEquallyButton(
                                isActive = state.isShareEqually,
                                onClick = { onIntent(ExpenseUiIntent.ToggleShareEqually) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                .padding(16.dp)
                        ) {
                            state.participants.forEachIndexed { index, participant ->
                                ParticipantExpenseRow(
                                    name = participant.profile.name,
                                    isSelected = participant.isSelected,
                                    isShareEquallyActive = state.isShareEqually,
                                    percentage = participant.percentage,
                                    amount = participant.amount,
                                    onToggleSelection = { onIntent(ExpenseUiIntent.ToggleParticipant(participant.profile.id)) },
                                    onPercentageChange = { onIntent(ExpenseUiIntent.ParticipantPercentageChanged(participant.profile.id, it)) },
                                    onAmountChange = { onIntent(ExpenseUiIntent.ParticipantAmountChanged(participant.profile.id, it)) }
                                )

                                if (index < state.participants.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    ExpenseActionButtons(
                        onConfirm = { onIntent(ExpenseUiIntent.ClickSave) },
                        onCancel = { onIntent(ExpenseUiIntent.ClickCancel) },
                        onDelete = { onIntent(ExpenseUiIntent.ClickDelete) }
                    )
                }
            }
        }
    }
}