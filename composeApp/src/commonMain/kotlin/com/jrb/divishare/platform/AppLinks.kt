package com.jrb.divishare.platform

import com.jrb.divishare.domain.model.INVITATION_CODE_LENGTH
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface AppLink {
    data class Join(val code: String) : AppLink
    data class OpenGroup(val groupId: String) : AppLink
}

/**
 * What a link or a notification asks the app to open. It waits here until there is somebody signed in and the screen that
 * can do it is there. The addresses are divishare://join/CODE and divishare://group/ID, and in the browser ?join= and ?group=.
 */
object AppLinks {
    private val waiting = MutableStateFlow<AppLink?>(null)
    val pending: StateFlow<AppLink?> = waiting

    fun open(url: String) {
        linkOf(url)?.let { waiting.value = it }
    }

    fun openGroup(groupId: String) {
        waiting.value = AppLink.OpenGroup(groupId)
    }

    fun done(link: AppLink) {
        waiting.compareAndSet(link, null)
    }
}

private val JoinAddress = Regex("(?:divishare://join/|[?&]join=|/i/)([A-Za-z0-9]{$INVITATION_CODE_LENGTH})(?![A-Za-z0-9])")
private val GroupAddress = Regex("(?:divishare://group/|[?&]group=)([0-9a-fA-F-]{36})(?![0-9a-fA-F-])")

fun linkOf(url: String): AppLink? = JoinAddress.find(url)?.let { AppLink.Join(it.groupValues[1].uppercase()) }
    ?: GroupAddress.find(url)?.let { AppLink.OpenGroup(it.groupValues[1].lowercase()) }
