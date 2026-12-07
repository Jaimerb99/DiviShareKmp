package com.jrb.divishare.presentation.component

import androidx.compose.runtime.Composable

/**
 * Returns an action that asks for access to the contacts of the device and reports the answer through
 * [onResult]. When the access was already granted it answers right away without showing anything.
 * Platforms without an address book answer true and let the reader report that it is not supported.
 */
@Composable
expect fun rememberContactsPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit
