package com.jrb.divishare.presentation.common

import com.jrb.divishare.domain.model.DiviError
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.error_account_not_activated
import divishare.composeapp.generated.resources.error_expense_closed
import divishare.composeapp.generated.resources.error_expense_gone
import divishare.composeapp.generated.resources.error_expense_partly_settled
import divishare.composeapp.generated.resources.error_network
import divishare.composeapp.generated.resources.error_not_supported
import divishare.composeapp.generated.resources.error_unauthorized
import divishare.composeapp.generated.resources.error_unknown

fun DiviError.toUiText(): UiText = when (this) {
    DiviError.NetworkError -> UiText.Resource(Res.string.error_network)
    DiviError.Unauthorized -> UiText.Resource(Res.string.error_unauthorized)
    DiviError.NotSupported -> UiText.Resource(Res.string.error_not_supported)
    DiviError.ExpensePartlySettled -> UiText.Resource(Res.string.error_expense_partly_settled)
    DiviError.ExpenseClosed -> UiText.Resource(Res.string.error_expense_closed)
    DiviError.ExpenseGone -> UiText.Resource(Res.string.error_expense_gone)
    DiviError.Unknown -> UiText.Resource(Res.string.error_unknown)
    DiviError.AccountNotActivated -> UiText.Resource(Res.string.error_account_not_activated)
    is DiviError.Conflict -> message?.let { UiText.Dynamic(it) } ?: UiText.Resource(Res.string.error_unknown)
    is DiviError.Custom -> UiText.Dynamic(message)
}