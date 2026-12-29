package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

actual fun createPushGateway(): PushGateway? = null

@Composable
actual fun rememberNoticePermission(onResult: (Boolean) -> Unit): () -> Unit = { onResult(true) }
