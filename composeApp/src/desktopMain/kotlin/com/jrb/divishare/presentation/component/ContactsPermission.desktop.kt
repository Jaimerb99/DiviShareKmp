package com.jrb.divishare.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberContactsPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val currentOnResult = rememberUpdatedState(onResult)
    // There is no address book to ask for; the reader reports that it is not supported
    return remember { { currentOnResult.value(true) } }
}
