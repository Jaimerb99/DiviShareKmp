package com.jrb.divishare.presentation.screens.activity

import androidx.compose.runtime.Composable
import com.jrb.divishare.domain.model.ActivityChange
import com.jrb.divishare.domain.model.ActivityField
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.presentation.model.label
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.toCentsOrNull
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.change_amount
import divishare.composeapp.generated.resources.change_category
import divishare.composeapp.generated.resources.change_date
import divishare.composeapp.generated.resources.change_description
import divishare.composeapp.generated.resources.change_payer
import divishare.composeapp.generated.resources.change_shares
import divishare.composeapp.generated.resources.former_member
import org.jetbrains.compose.resources.stringResource

/** "Importe: de 100,00 € a 80,00 €". Null for something that this version does not know how to say. */
@Composable
fun ActivityChange.inWords(currency: String): String? {
    val message = when (field) {
        ActivityField.DESCRIPTION -> Res.string.change_description
        ActivityField.AMOUNT -> Res.string.change_amount
        ActivityField.PAYER -> Res.string.change_payer
        ActivityField.DATE -> Res.string.change_date
        ActivityField.CATEGORY -> Res.string.change_category
        ActivityField.SHARES -> return stringResource(Res.string.change_shares)
        else -> return null
    }
    val old = valueInWords(before, currency) ?: return null
    val new = valueInWords(after, currency) ?: return null
    return if (old == new) null else stringResource(message, old, new)
}

@Composable
private fun ActivityChange.valueInWords(value: String?, currency: String): String? = when (field) {
    ActivityField.AMOUNT -> value?.toCentsOrNull()?.let { formatMoney(it, currency) }
    ActivityField.DATE -> value?.toLongOrNull()?.let { formatMillisDateOnly(it, withYear = false) }
    ActivityField.CATEGORY -> value?.let { stringResource(ExpenseCategory.of(it).label) }
    ActivityField.PAYER -> value?.ifBlank { stringResource(Res.string.former_member) }
    else -> value
}
