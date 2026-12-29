package com.jrb.divishare.domain.model

sealed interface DiviError {
    data object NetworkError : DiviError
    data object Unauthorized : DiviError
    data object NotSupported : DiviError
    /** The action needs the server and the account only exists on this device so far. */
    data object AccountNotActivated : DiviError
    /** The server refuses the request because it clashes with something that exists (for example a taken email). */
    data class Conflict(val message: String?) : DiviError
    // Some people have paid the expense and others have not, so it cannot be deleted yet
    data object ExpensePartlySettled : DiviError
    // Somebody else has deleted it meanwhile
    data object ExpenseGone : DiviError
    // Everybody has paid it: what is finished is not changed
    data object ExpenseClosed : DiviError
    data object Unknown : DiviError
    data class Custom(val message: String) : DiviError
}
