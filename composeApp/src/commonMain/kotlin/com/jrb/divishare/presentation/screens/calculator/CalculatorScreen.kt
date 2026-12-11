package com.jrb.divishare.presentation.screens.calculator

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.component.AmountRegex
import com.jrb.divishare.presentation.component.CurrencySelector
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.formatDecimal
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.toCents
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.calculator_amount
import divishare.composeapp.generated.resources.calculator_converted
import divishare.composeapp.generated.resources.calculator_loading
import divishare.composeapp.generated.resources.calculator_no_pair
import divishare.composeapp.generated.resources.calculator_no_rates
import divishare.composeapp.generated.resources.calculator_offline
import divishare.composeapp.generated.resources.calculator_rate_title
import divishare.composeapp.generated.resources.calculator_rate_value
import divishare.composeapp.generated.resources.calculator_retry
import divishare.composeapp.generated.resources.calculator_swap_desc
import divishare.composeapp.generated.resources.calculator_title
import divishare.composeapp.generated.resources.calculator_updated
import divishare.composeapp.generated.resources.ic_interchange
import divishare.composeapp.generated.resources.value_unavailable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ContentMaxWidth = 560.dp
private val SwapButtonSize = 44.dp
private const val RATE_DECIMALS = 4
private const val SMALL_RATE_DECIMALS = 6
private const val SMALL_RATE_LIMIT = 0.01
private const val DIVIDER_ALPHA = 0.3f

@Composable
fun CalculatorScreen(viewModel: CalculatorViewModel = koinViewModel()) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        // The view model outlives the tab, so the rates are checked again every time it is shown
        viewModel.sendIntent(CalculatorUiIntent.LoadRates)
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                // showFeedback suspends until dismissed, so it must not block the collector
                is CalculatorUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CalculatorContent(state = state, onIntent = viewModel::sendIntent)
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@Composable
private fun CalculatorContent(state: CalculatorUiState, onIntent: (CalculatorUiIntent) -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = DiviShareDimens.ScreenPadding,
                    top = DiviShareDimens.SpacingMedium,
                    end = DiviShareDimens.ScreenPadding,
                    bottom = DiviShareDimens.SpacingMedium + LocalBottomBarInset.current
                ),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge)
        ) {
            Text(
                text = stringResource(Res.string.calculator_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            ConversionCard(state = state, onIntent = onIntent)
            RateInfo(state = state, onRetry = { onIntent(CalculatorUiIntent.LoadRates) })
        }
    }
}

@Composable
private fun ConversionCard(state: CalculatorUiState, onIntent: (CalculatorUiIntent) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusLarge),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(modifier = Modifier.padding(DiviShareDimens.SpacingLarge)) {
            Text(text = stringResource(Res.string.calculator_amount), style = MaterialTheme.typography.labelMedium)
            CurrencyRow(selector = { SlotSelector(CurrencySlot.FROM, state, onIntent) }) {
                AmountInput(value = state.amount, onValueChange = { onIntent(CalculatorUiIntent.AmountChanged(it)) })
            }

            SwapDivider(onClick = { onIntent(CalculatorUiIntent.SwapCurrencies) })

            Text(text = stringResource(Res.string.calculator_converted), style = MaterialTheme.typography.labelMedium)
            CurrencyRow(selector = { SlotSelector(CurrencySlot.TO, state, onIntent) }) {
                Text(
                    text = state.converted?.toCents()?.formatCents() ?: stringResource(Res.string.value_unavailable),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SlotSelector(slot: CurrencySlot, state: CalculatorUiState, onIntent: (CalculatorUiIntent) -> Unit) {
    CurrencySelector(
        currency = if (slot == CurrencySlot.FROM) state.from else state.to,
        currencies = state.currencies,
        expanded = state.pickingSlot == slot,
        title = stringResource(if (slot == CurrencySlot.FROM) Res.string.calculator_amount else Res.string.calculator_converted),
        note = stringResource(Res.string.calculator_rate_title),
        noteIcon = Icons.Default.Info,
        onOpen = { onIntent(CalculatorUiIntent.ClickCurrency(slot)) },
        onSelect = { onIntent(CalculatorUiIntent.CurrencySelected(it)) },
        onDismiss = { onIntent(CalculatorUiIntent.DismissPicker) }
    )
}

@Composable
private fun CurrencyRow(selector: @Composable () -> Unit, value: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DiviShareDimens.SpacingMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        selector()
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Row(verticalAlignment = Alignment.CenterVertically, content = value)
        }
    }
}

@Composable
private fun AmountInput(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = { if (it.matches(AmountRegex)) onValueChange(it.replace(',', '.')) },
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onPrimaryContainer),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SwapDivider(onClick: () -> Unit) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = DIVIDER_ALPHA))
        Image(
            painter = painterResource(Res.drawable.ic_interchange),
            contentDescription = stringResource(Res.string.calculator_swap_desc),
            modifier = Modifier
                .size(SwapButtonSize)
                .clip(CircleShape)
                .clickable(onClick = onClick)
        )
    }
}

@Composable
private fun RateInfo(state: CalculatorUiState, onRetry: () -> Unit) {
    val rate = state.unitRate
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
        Text(
            text = stringResource(Res.string.calculator_rate_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (rate != null) {
            val decimals = if (rate >= SMALL_RATE_LIMIT) RATE_DECIMALS else SMALL_RATE_DECIMALS
            Text(
                text = stringResource(Res.string.calculator_rate_value, state.from, formatDecimal(rate, decimals), state.to),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        } else if (state.rates != null) {
            StatusText(stringResource(Res.string.calculator_no_pair))
        }
        RatesStatus(state = state, onRetry = onRetry)
    }
}

@Composable
private fun RatesStatus(state: CalculatorUiState, onRetry: () -> Unit) {
    val rates = state.rates
    when {
        state.isRefreshing && rates == null -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.size(DiviShareDimens.SpacingSmall))
            StatusText(stringResource(Res.string.calculator_loading))
        }
        rates == null -> {
            StatusText(stringResource(Res.string.calculator_no_rates))
            RetryButton(onRetry)
        }
        state.refreshFailed -> {
            StatusText(stringResource(Res.string.calculator_offline, formatMillisDateOnly(rates.updatedAt)))
            RetryButton(onRetry)
        }
        else -> StatusText(stringResource(Res.string.calculator_updated, formatMillisDateOnly(rates.updatedAt)))
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(Res.string.calculator_retry)) }
}
