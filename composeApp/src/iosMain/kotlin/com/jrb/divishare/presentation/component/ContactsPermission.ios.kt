package com.jrb.divishare.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.Contacts.CNContactStore
import platform.Contacts.CNEntityType
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberContactsPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val currentOnResult = rememberUpdatedState(onResult)

    return remember {
        {
            // Answers without a prompt when the user already decided
            CNContactStore().requestAccessForEntityType(CNEntityType.CNEntityTypeContacts) { granted, _ ->
                dispatch_async(dispatch_get_main_queue()) { currentOnResult.value(granted) }
            }
        }
    }
}
