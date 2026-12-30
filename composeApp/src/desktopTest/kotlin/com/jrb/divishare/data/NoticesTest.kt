package com.jrb.divishare.data

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.createApiClient
import com.jrb.divishare.data.remote.datasource.NoticeRemoteDataSource
import com.jrb.divishare.data.repo.NoticeRepositoryImpl
import com.jrb.divishare.domain.repo.NoticeKind
import com.jrb.divishare.platform.NoticeAlarm
import com.jrb.divishare.platform.NoticePoller
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** An Android phone, that asks by itself and can also be woken up. */
class NoticesTest {
    private var news = """{"title":"Viaje","body":"Cena","groupId":"g"}"""
    private val asked = CopyOnWriteArrayList<String>()

    private fun phone(hasFirebase: Boolean?, alarm: NoticeAlarm?, block: suspend (NoticeRepositoryImpl) -> Unit) = runBlocking {
        val threads = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            executor = threads
            createContext("/") { call ->
                val body = call.requestBody.readBytes().decodeToString()
                asked += "${call.requestMethod} ${call.requestURI} $body"
                val answer = when {
                    call.requestURI.path.endsWith("/key") -> if (hasFirebase == null) """{"publicKey":"k"}""" else """{"publicKey":"k","hasFirebase":$hasFirebase}"""
                    call.requestURI.query == "after=5" -> """{"lastId":6,"items":[$news]}""".also { Thread.sleep(100) }
                    call.requestURI.query == null -> """{"lastId":5}"""
                    else -> """{"lastId":6}"""
                }.encodeToByteArray()
                call.responseHeaders.add("Content-Type", "application/json")
                call.sendResponseHeaders(200, answer.size.toLong())
                call.responseBody.use { it.write(answer) }
            }
            start()
        }
        val folder = Files.createTempDirectory("divishare").toFile()
        val store = createDataStore { folder.resolve("t.preferences_pb").absolutePath }
        val session = SessionLocalDataSource(store).apply { saveSession(Session("me", "me@test.com", "access", "refresh")) }
        val client = createApiClient(ApiConfig("http://127.0.0.1:${server.address.port}/"), session)
        val poller = object : NoticePoller { override fun start() {} ; override fun stop() {} }
        try {
            block(NoticeRepositoryImpl(NoticeRemoteDataSource(client), PreferencesLocalDataSource(store), session, null, poller, alarm))
        } finally {
            client.close()
            server.stop(0)
            threads.shutdownNow()
        }
    }

    private fun registered() = asked.filter { it.startsWith("PUT") }

    @Test
    fun thePhoneGivesItsAddressWhenTheServerCanUseIt() = phone(true, { it("token-1") }) { notices ->
        notices.turnOn()
        assertContains(registered().single(), "\"address\":\"fcm:token-1\"")
        notices.turnOff()
        assertTrue(asked.last().startsWith("DELETE"), asked.last())
    }

    @Test
    fun itStillHasNoticesWithoutFirebaseInTheAppInTheServerOrInThePhone() {
        phone(true, null) { it.turnOn(); assertTrue(it.observeIsOn().first()) }
        phone(false, { it("token-1") }) { it.turnOn(); assertTrue(it.observeIsOn().first()) }
        // A server from before
        phone(null, { it("token-1") }) { it.turnOn(); assertTrue(it.observeIsOn().first()) }
        phone(true, { it(null) }) { it.turnOn(); assertTrue(it.observeIsOn().first()) }
        assertEquals(emptyList(), registered())
    }

    @Test
    fun theAlarmAndThePollerTogetherTellItOnce() = phone(true, { it("token-1") }) { notices ->
        notices.turnOn()
        val told = runBlocking { List(4) { async(Dispatchers.IO) { notices.takeNews() } }.awaitAll() }
        assertEquals(1, told.flatten().size)
    }

    @Test
    fun aServerFromBeforeAndOneOfNowAreUnderstood() {
        phone(false, null) { notices ->
            notices.turnOn()
            assertEquals(listOf("Viaje" to "Cena"), notices.takeNews().map { it.title to it.text })
        }
        news = """{"title":"Viaje","body":"x","groupId":"g","cards":[{"title":"2 gastos nuevos","text":"Te tocan 5 €","kind":"EXPENSE","lines":["a","b"]},
            {"title":"¿Te ha pagado Ana 5 €?","text":"Confírmalo","kind":"PAYMENT","paymentId":"p"},{"title":"t","text":"x","kind":"FUTURE"}]}""".replace("\n", "")
        phone(false, null) { notices ->
            notices.turnOn()
            val told = notices.takeNews()
            assertEquals(listOf(NoticeKind.EXPENSE, NoticeKind.PAYMENT, NoticeKind.EXPENSE), told.map { it.kind })
            assertEquals(listOf("a", "b"), told[0].lines)
            assertEquals("p", told[1].paymentId)
            assertTrue(told.all { it.groupName == "Viaje" })
        }
    }
}
