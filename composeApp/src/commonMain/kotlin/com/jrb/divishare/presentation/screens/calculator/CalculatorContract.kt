package com.jrb.divishare.presentation.screens.calculator

import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.domain.model.FallbackCurrencies
import com.jrb.divishare.domain.model.USD
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.utils.toDecimalOrNull

enum class CurrencySlot { FROM, TO }

data class CalculatorUiState(
    val amount: String = "100",
    val from: String = DEFAULT_CURRENCY,
    val to: String = USD,
    val rates: ExchangeRates? = null,
    val isRefreshing: Boolean = true,
    // The last refresh failed: the rates on screen, if any, are the ones kept from before
    val refreshFailed: Boolean = false,
    val pickingSlot: CurrencySlot? = null
) : BaseContract.UiState {

    // An empty field counts as zero, so clearing it shows 0 instead of a dash
    val converted: Double? get() = rates?.convert(amount.toDecimalOrNull() ?: 0.0, from, to)

    val unitRate: Double? get() = rates?.convert(1.0, from, to)

    // The server's list once it is known; the common ones until then
    val currencies: List<String> get() = rates?.currencies ?: FallbackCurrencies
}

sealed class CalculatorUiIntent : BaseContract.UiIntent {
    data object LoadRates : CalculatorUiIntent()
    data class AmountChanged(val amount: String) : CalculatorUiIntent()
    data object SwapCurrencies : CalculatorUiIntent()
    data class ClickCurrency(val slot: CurrencySlot) : CalculatorUiIntent()
    data class CurrencySelected(val currency: String) : CalculatorUiIntent()
    data object DismissPicker : CalculatorUiIntent()
}

sealed class CalculatorUiEffect : BaseContract.UiEffect {
    data class ShowError(val message: UiText) : CalculatorUiEffect()
}
