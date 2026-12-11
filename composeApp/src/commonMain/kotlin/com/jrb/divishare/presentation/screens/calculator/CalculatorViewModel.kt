package com.jrb.divishare.presentation.screens.calculator

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.USD
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

private const val FALLBACK_TARGET = "EUR"

class CalculatorViewModel(
    private val currencyRepository: CurrencyRepository,
    private val settingsRepository: SettingsRepository
) : BaseViewModel<CalculatorUiState, CalculatorUiIntent, CalculatorUiEffect>() {

    override val initialState = CalculatorUiState()

    // Declared before the init block, which starts the first refresh
    private var refreshJob: Job? = null

    init {
        currencyRepository.observeRates()
            .onEach { rates -> updateState { copy(rates = rates) } }
            .launchIn(viewModelScope)

        // Starts from the person's own currency, and follows it when it changes in the settings. The target stays as
        // chosen unless it is the same currency, which goes to the dollar (or to the euro when that is the dollar)
        settingsRepository.observeSettings()
            .map { it.defaultCurrency }
            .distinctUntilChanged()
            .onEach { from ->
                updateState { copy(from = from, to = to.takeIf { it != from } ?: if (from == USD) FALLBACK_TARGET else USD) }
            }
            .launchIn(viewModelScope)
        refresh()
    }

    override fun reduce(intent: CalculatorUiIntent) {
        when (intent) {
            is CalculatorUiIntent.LoadRates -> refresh()
            is CalculatorUiIntent.AmountChanged -> updateState { copy(amount = intent.amount) }
            is CalculatorUiIntent.SwapCurrencies -> updateState { copy(from = to, to = from) }
            is CalculatorUiIntent.ClickCurrency -> updateState { copy(pickingSlot = intent.slot) }
            is CalculatorUiIntent.DismissPicker -> updateState { copy(pickingSlot = null) }
            is CalculatorUiIntent.CurrencySelected -> updateState {
                when (pickingSlot) {
                    CurrencySlot.FROM -> copy(from = intent.currency, pickingSlot = null)
                    CurrencySlot.TO -> copy(to = intent.currency, pickingSlot = null)
                    null -> this
                }
            }
        }
    }

    private fun refresh() {
        if (refreshJob?.isActive == true) return
        updateState { copy(isRefreshing = true) }
        refreshJob = viewModelScope.launch {
            val result = currencyRepository.refreshRates()
            updateState { copy(isRefreshing = false, refreshFailed = result is DiviResult.Error) }
            if (result is DiviResult.Error) sendEffect(CalculatorUiEffect.ShowError(result.error.toUiText()))
        }
    }
}
