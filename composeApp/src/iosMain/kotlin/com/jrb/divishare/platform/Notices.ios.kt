package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

// An iPhone only lets Apple's own service wake it up, and that needs a paid developer account. Until then, the web version
// added to the home screen does have notifications
actual fun createPushGateway(): PushGateway? = null

@Composable
actual fun rememberNoticePermission(onResult: (Boolean) -> Unit): () -> Unit = { onResult(true) }
