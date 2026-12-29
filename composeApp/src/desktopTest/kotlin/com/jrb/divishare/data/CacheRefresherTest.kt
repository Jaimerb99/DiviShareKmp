package com.jrb.divishare.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.db.entity.OperationType
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.createApiClient
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.data.sync.Outbox
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals

/** Answers that arrive late, with a small server that decides when to give each one. */
class CacheRefresherTest {

    private fun group(name: String) =
        """[{"id":"g","name":"$name","currency":"EUR","icon":"general","createdById":"me","createdAt":1,"updatedAt":1,"members":[]}]"""

    private fun withServer(answer: suspend (call: Int) -> String, block: suspend CoroutineScope.(CacheRefresher, Outbox, suspend () -> String?) -> Unit) = runBlocking {
        val calls = AtomicInteger()
        val threads = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = threads
        server.createContext("/") { exchange ->
            val body = runBlocking { answer(calls.incrementAndGet()) }.encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val database = Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val folder = Files.createTempDirectory("divishare").toFile()
        val session = SessionLocalDataSource(createDataStore { folder.resolve("test.preferences_pb").absolutePath })
        session.saveSession(Session("me", "me@test.com", "access", "refresh"))
        val client = createApiClient(ApiConfig("http://127.0.0.1:${server.address.port}/"), session)
        val outbox = Outbox(database.pendingOperationDao(), database.groupDao(), database.expenseDao(), database.settlementDao(), session)
        val refresher = CacheRefresher(
            GroupRemoteDataSource(client), ExpenseRemoteDataSource(client), SettlementRemoteDataSource(client),
            database.groupDao(), database.expenseDao(), database.settlementDao(), outbox
        )
        try {
            block(refresher, outbox) { database.groupDao().observeGroup("g").first()?.group?.name }
        } finally {
            client.close()
            server.stop(0)
            threads.shutdownNow()
            database.close()
        }
    }

    @Test
    fun aLateAnswerDoesNotCoverANewerOne() {
        val arrived = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        withServer({ call ->
            if (call == 1) {
                arrived.complete(Unit)
                release.await()
                group("old")
            } else group("new")
        }) { refresher, _, name ->
            val late = async(Dispatchers.IO) { refresher.refreshGroups() }
            arrived.await()
            refresher.refreshGroups()
            release.complete(Unit)
            late.await()

            assertEquals("new", name())
        }
    }

    @Test
    fun whatWasSentWhileAskingIsNotLost() {
        val arrived = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        withServer({ call ->
            if (call == 1) {
                arrived.complete(Unit)
                release.await()
                group("before the change")
            } else group("after the change")
        }) { refresher, outbox, name ->
            outbox.enqueue(OperationType.UPDATE_GROUP, "g", "g", "{}")
            val asked = async(Dispatchers.IO) { refresher.refreshGroups() }
            arrived.await()
            outbox.complete(outbox.runnable("me").single())
            release.complete(Unit)
            asked.await()

            assertEquals("after the change", name())
        }
    }
}
