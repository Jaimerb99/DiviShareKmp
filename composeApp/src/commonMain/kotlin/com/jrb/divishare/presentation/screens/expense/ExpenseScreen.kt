package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.expense_delete_message
import divishare.composeapp.generated.resources.expense_paid_by
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExpenseScreen(
    groupId: String,
    expenseId: String? = null,
    viewModel: ExpenseViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(groupId, expenseId) {
        viewModel.sendIntent(ExpenseUiIntent.LoadExpense(groupId, expenseId))
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ExpenseUiEffect.NavigateBack -> onBack()
                // showFeedback suspends until dismissed, so it must not block the collector
                is ExpenseUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExpenseContent(
            state = state,
            onIntent = { viewModel.sendIntent(it) }
        )
        FeedbackSnackbarHost(snackbarHostState)
    }

    if (state.showDeleteConfirmation) {
        CustomAlertDialog(
            description = stringResource(Res.string.expense_delete_message),
            onDismiss = { viewModel.sendIntent(ExpenseUiIntent.DismissDelete) },
            onConfirm = { viewModel.sendIntent(ExpenseUiIntent.ConfirmDelete) },
            onCancel = { viewModel.sendIntent(ExpenseUiIntent.DismissDelete) }
        )
    }
}

@Composable
private fun PayerSelector(
    state: ExpenseUiState,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(
            text = stringResource(Res.string.expense_paid_by),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            items(state.participants, key = { it.member.id }) { participant ->
                FilterChip(
                    selected = participant.member.id == state.payerId,
                    // The payer cannot change once the expense exists
                    enabled = !state.isEditing,
                    onClick = { onSelect(participant.member.id) },
                    label = { Text(participant.member.displayName) }
                )
            }
        }
    }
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
                    .padding(start = 24.dp, end = 24.dp, bottom = LocalBottomBarInset.current)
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
                        PayerSelector(state = state, onSelect = { onIntent(ExpenseUiIntent.PayerChanged(it)) })
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AmountInputBlock(
                                amount = state.totalAmount,
                                onAmountChange = { onIntent(ExpenseUiIntent.AmountChanged(it)) },
                                currencySymbol = currencySymbol(state.currency),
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
                                    name = participant.member.displayName,
                                    isSelected = participant.isSelected,
                                    isShareEquallyActive = state.isShareEqually,
                                    percentage = participant.percentage,
                                    amount = participant.amount,
                                    currencySymbol = currencySymbol(state.currency),
                                    onToggleSelection = { onIntent(ExpenseUiIntent.ToggleParticipant(participant.member.id)) },
                                    onPercentageChange = { onIntent(ExpenseUiIntent.ParticipantPercentageChanged(participant.member.id, it)) },
                                    onAmountChange = { onIntent(ExpenseUiIntent.ParticipantAmountChanged(participant.member.id, it)) }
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