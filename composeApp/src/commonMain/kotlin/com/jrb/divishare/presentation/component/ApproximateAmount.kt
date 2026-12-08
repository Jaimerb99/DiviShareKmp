package com.jrb.divishare.presentation.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.utils.formatCents
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.approx_amount
import org.jetbrains.compose.resources.stringResource

/**
 * "≈ 12.34 USD": what an amount is worth in the person's preferred currency, as a hint next to the real one.
 * Null when there is nothing to add: same currency, a zero amount, or no rate known (never fetched, or unsupported currency).
 */
@Composable
fun approximateAmountText(cents: Long, from: String, to: String, rates: ExchangeRates?): String? {
    if (from == to || cents == 0L) return null
    val converted = rates?.convertCents(cents, from, to) ?: return null
    return stringResource(Res.string.approx_amount, converted.formatCents(), to)
}

@Composable
fun ApproximateAmount(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
