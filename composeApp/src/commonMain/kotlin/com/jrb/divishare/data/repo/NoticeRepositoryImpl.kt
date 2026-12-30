package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.datasource.NoticeRemoteDataSource
import com.jrb.divishare.data.remote.dto.RegisterPushRequestDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.Notice
import com.jrb.divishare.domain.repo.NoticeKind
import com.jrb.divishare.domain.repo.NoticeRepository
import com.jrb.divishare.domain.repo.NoticesAnswer
import com.jrb.divishare.platform.NoticeAlarm
import com.jrb.divishare.platform.NoticePoller
import com.jrb.divishare.platform.PushGateway
import com.jrb.divishare.platform.PushPermission
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val ALARM_WAIT_MS = 15_000L

class NoticeRepositoryImpl(
    private val remote: NoticeRemoteDataSource,
    private val preferences: PreferencesLocalDataSource,
    private val session: SessionLocalDataSource,
    // At most one of the two, depending on the platform
    private val gateway: PushGateway?,
    private val poller: NoticePoller?,
    // Together with the poller, that goes on as a safety net
    private val alarm: NoticeAlarm? = null
) : NoticeRepository {

    private val taking = Mutex()

    override val isAvailable = gateway != null || poller != null
    override val canTest = gateway != null

    override fun observeIsOn(): Flow<Boolean> = preferences.observeNoticesOn()
    override fun observeWasOffered(): Flow<Boolean> = preferences.observeNoticesOffered()
    override suspend fun setOffered() = preferences.setNoticesOffered()

    override suspend fun turnOn(): DiviResult<NoticesAnswer> = session.activatedOnly {
        preferences.setNoticesOffered()
        when (gateway?.permission) {
            PushPermission.NEEDS_INSTALL -> return@activatedOnly DiviResult.Success(NoticesAnswer.NEEDS_INSTALL)
            PushPermission.DENIED -> return@activatedOnly DiviResult.Success(NoticesAnswer.BLOCKED)
            else -> Unit
        }
        safeApiCall {
            val isOn = if (gateway != null) register(gateway, ask = true) else {
                preferences.setLastNotice(remote.since(null).lastId)
                poller?.start()
                true
            }
            if (isOn) preferences.setNoticesOn(true)
            // If it cannot be, the phone still asks by itself every so often
            if (isOn) registerAlarm()
            if (isOn) NoticesAnswer.ON else NoticesAnswer.BLOCKED
        }
    }

    private suspend fun register(gateway: PushGateway, ask: Boolean): Boolean {
        val address = gateway.address(remote.key().publicKey, ask) ?: return false
        remote.register(RegisterPushRequestDto(session.getOrCreateDeviceId(), address.address, address.publicKey, address.authSecret))
        return true
    }

    private suspend fun registerAlarm() {
        if (alarm == null) return
        safeApiCall {
            if (!remote.key().hasFirebase) return@safeApiCall
            val address = withTimeoutOrNull(ALARM_WAIT_MS) { suspendCancellableCoroutine { call -> alarm.address { if (call.isActive) call.resume(it) } } }
            if (address != null) remote.register(RegisterPushRequestDto(session.getOrCreateDeviceId(), "fcm:$address", "", ""))
        }
    }

    override suspend fun turnOff() {
        preferences.setNoticesOn(false)
        poller?.stop()
        if (gateway != null) {
            // Without a connection the browser forgets it anyway, and the server finds out the next time it writes
            safeApiCall { gateway.forget() }
        }
        if (gateway != null || alarm != null) safeApiCall { remote.forget(session.getOrCreateDeviceId()) }
    }

    override suspend fun test(): DiviResult<Unit> = session.activatedOnly { safeApiCall { remote.test(session.getOrCreateDeviceId()) } }

    override suspend fun keep() {
        if (!canAsk()) return
        poller?.start()
        registerAlarm()
        if (gateway != null) safeApiCall { if (!register(gateway, ask = false)) preferences.setNoticesOn(false) }
    }

    override suspend fun markSeen() {
        if (poller != null && canAsk()) safeApiCall { preferences.setLastNotice(remote.since(null).lastId) }
    }

    // One at a time: the alarm and the poller can come together, and it would be told twice
    override suspend fun takeNews(): List<Notice> = taking.withLock {
        if (!canAsk()) return emptyList()
        val news = (safeApiCall { remote.since(preferences.getLastNotice()) } as? DiviResult.Success)?.data ?: return emptyList()
        preferences.setLastNotice(news.lastId)
        news.items.flatMap { item ->
            if (item.cards.isEmpty()) listOf(Notice(item.groupId, item.title, item.title, item.body))
            else item.cards.map { card ->
                val kind = NoticeKind.entries.firstOrNull { it.name == card.kind } ?: NoticeKind.EXPENSE
                Notice(item.groupId, item.title, card.title, card.text, kind, card.lines, card.paymentId)
            }
        }
    }

    private suspend fun canAsk(): Boolean = preferences.observeNoticesOn().first() && !session.isLocalAccount() && session.getSession() != null
}
