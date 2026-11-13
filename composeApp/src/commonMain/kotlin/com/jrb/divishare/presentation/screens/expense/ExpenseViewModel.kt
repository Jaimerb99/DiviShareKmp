package com.jrb.divishare.presentation.screens.expense

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.common.BaseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ExpenseViewModel : BaseViewModel<ExpenseUiState, ExpenseUiIntent, ExpenseUiEffect>() {
    override val initialState = ExpenseUiState()

    override fun reduce(intent: ExpenseUiIntent) {
        when (intent) {
            is ExpenseUiIntent.LoadExpense -> loadMockData()
            is ExpenseUiIntent.NameChanged -> updateState { copy(expenseName = intent.name) }
            is ExpenseUiIntent.AmountChanged -> {
                updateState { copy(totalAmount = intent.amount) }
                if (currentState.isShareEqually) recalculateEqually()
            }
            is ExpenseUiIntent.ToggleShareEqually -> {
                val toggled = !currentState.isShareEqually
                updateState { copy(isShareEqually = toggled) }
                if (toggled) recalculateEqually()
            }
            is ExpenseUiIntent.ToggleParticipant -> {
                val updatedList = currentState.participants.map {
                    if (it.profile.id == intent.profileId) it.copy(isSelected = !it.isSelected) else it
                }
                updateState { copy(participants = updatedList) }
                if (currentState.isShareEqually) recalculateEqually()
            }
            is ExpenseUiIntent.ParticipantPercentageChanged -> {
                val updatedList = currentState.participants.map {
                    if (it.profile.id == intent.profileId) it.copy(percentage = intent.percentage) else it
                }
                updateState { copy(participants = updatedList) }
            }
            is ExpenseUiIntent.ParticipantAmountChanged -> {
                val updatedList = currentState.participants.map {
                    if (it.profile.id == intent.profileId) it.copy(amount = intent.amount) else it
                }
                updateState { copy(participants = updatedList) }
            }
            is ExpenseUiIntent.ClickSave -> sendEffect(ExpenseUiEffect.NavigateBack)
            is ExpenseUiIntent.ClickCancel -> sendEffect(ExpenseUiEffect.NavigateBack)
            is ExpenseUiIntent.ClickDelete -> sendEffect(ExpenseUiEffect.NavigateBack)
        }
    }

    private fun recalculateEqually() {
        val total = currentState.totalAmount.toDoubleOrNull() ?: 0.0
        val selectedCount = currentState.participants.count { it.isSelected }

        if (selectedCount == 0 || total == 0.0) {
            updateState {
                copy(participants = participants.map {
                    if (it.isSelected) it.copy(amount = "", percentage = "") else it.copy(amount = "", percentage = "")
                })
            }
            return
        }

        val splitAmount = total / selectedCount
        val splitPercentage = 100.0 / selectedCount

        val formattedAmount = formatAmount(splitAmount)
        val formattedPercentage = splitPercentage.roundToInt().toString()

        updateState {
            copy(participants = participants.map {
                if (it.isSelected) {
                    it.copy(amount = formattedAmount, percentage = formattedPercentage)
                } else {
                    it.copy(amount = "", percentage = "")
                }
            })
        }
    }

    private fun formatAmount(value: Double): String {
        val rounded = (value * 100.0).roundToInt() / 100.0
        val str = rounded.toString()
        return if (str.substringAfter(".", "").length == 1) "${str}0" else str
    }

    private fun loadMockData() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            delay(500)

            val mockParticipants = listOf(
                Profile("1", "Madison (You)"),
                Profile("2", "Alexis P."),
                Profile("3", "Bea S."),
                Profile("4", "Marie L.")
            ).map { ExpenseParticipantState(profile = it, isSelected = true) }

            updateState {
                copy(
                    isLoading = false,
                    participants = mockParticipants
                )
            }
        }
    }
}