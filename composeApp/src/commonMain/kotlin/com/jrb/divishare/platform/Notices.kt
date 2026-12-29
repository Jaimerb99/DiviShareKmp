package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** Where the server can reach this browser with the page closed, and the two keys to encrypt what it says. */
class PushAddress(val address: String, val publicKey: String, val authSecret: String)

enum class PushPermission {
    NOT_ASKED, GRANTED,
    /** Only the person can change it, in the settings of the browser. */
    DENIED,
    /** An iPhone or iPad with the app open in the browser: it has to be installed first. */
    NEEDS_INSTALL
}

/** Notifications that the server sends (Web Push). Only the browser has them. */
interface PushGateway {
    val permission: PushPermission

    /** Null when the person says no. With [ask] false it never shows anything. */
    suspend fun address(serverKey: String, ask: Boolean): PushAddress?
    suspend fun forget()
}

expect fun createPushGateway(): PushGateway?

/** Notifications that the device asks for by itself every so often, with the app closed. Only Android has them. */
interface NoticePoller {
    fun start()
    fun stop()
}

/** Asks for the permission of the system to show notifications. Where there is none, or it is asked later, the answer is yes. */
@Composable
expect fun rememberNoticePermission(onResult: (Boolean) -> Unit): () -> Unit
