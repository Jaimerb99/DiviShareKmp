package com.jrb.divishare.data.sync

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.dto.LiveNoticeDto
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

private const val FIRST_RETRY_MS = 2_000L
private const val LONGEST_RETRY_MS = 30_000L

/**
 * Keeps a connection to the server open while the app is in front, so a change made by someone else shows up
 * without asking for it. The server only says which group changed; the data comes through the usual calls.
 */
class LiveUpdateClient(
    private val client: HttpClient,
    private val config: ApiConfig,
    private val session: SessionLocalDataSource,
    private val refresher: CacheRefresher
) {

    // https becomes wss and http becomes ws
    private val liveUrl = config.baseUrl.replaceFirst("http", "ws") + ApiRoutes.LIVE

    /** Runs until it is cancelled; an account that only lives on the device has nobody to listen to. */
    suspend fun run() {
        combine(session.observeSignedIn(), session.observeLocalAccount()) { signedIn, local -> signedIn && !local }
            .collectLatest { canListen -> if (canListen) listenWithRetries() }
    }

    private suspend fun listenWithRetries() {
        var wait = FIRST_RETRY_MS
        while (true) {
            try {
                client.webSocket(urlString = liveUrl) {
                    wait = FIRST_RETRY_MS
                    // News sent while there was no connection is gone, so it is asked for once
                    refresher.refreshAll()
                    for (frame in incoming) {
                        if (frame is Frame.Text) onNotice(frame.readText())
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // No network or the server is restarting: it is tried again later
            }
            delay(wait)
            wait = (wait * 2).coerceAtMost(LONGEST_RETRY_MS)
        }
    }

    private suspend fun onNotice(text: String) {
        val notice = runCatching { apiJson.decodeFromString<LiveNoticeDto>(text) }.getOrNull() ?: return
        refresher.refreshGroupData(listOf(notice.groupId))
    }
}
