package com.jrb.divishare.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.createApiClient
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.repo.LocalLedger
import com.jrb.divishare.data.repo.SettlementRepositoryImpl
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.data.sync.Outbox
import com.jrb.divishare.data.sync.PaymentAnswer
import com.jrb.divishare.data.sync.PaymentAnswers
import com.jrb.divishare.data.sync.SyncTrigger
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/** The buttons of the notification of a payment, with a phone that did not have that payment yet. */
class PaymentAnswersTest {

    private fun answer(isPending: Boolean, hasArrived: Boolean, isServerThere: Boolean = true): Pair<PaymentAnswer, List<String>> = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { call ->
                val path = call.requestURI.path
                val items = if (path.contains("settlement") && isPending) {
                    """{"id":"p","groupId":"g","payerId":"m2","receiverId":"m1","amount":5.0,"method":"cash","createdAt":1,"updatedAt":1,"isPending":true}"""
                } else ""
                val body = if (path.endsWith("groups")) {
                    """[{"id":"g","name":"Viaje","currency":"EUR","icon":"general","createdById":"me","createdAt":1,"updatedAt":1,"members":[]}]"""
                } else """{"items":[$items],"page":1,"limit":100,"totalItems":1,"totalPages":1,"hasMore":false}"""
                val bytes = body.encodeToByteArray()
                call.responseHeaders.add("Content-Type", "application/json")
                call.sendResponseHeaders(if (isServerThere) 200 else 503, bytes.size.toLong())
                call.responseBody.use { it.write(bytes) }
            }
            start()
        }
        val database = Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val folder = Files.createTempDirectory("divishare").toFile()
        val session = SessionLocalDataSource(createDataStore { folder.resolve("test.preferences_pb").absolutePath })
        session.saveSession(Session("me", "me@test.com", "access", "refresh"))
        val client = createApiClient(ApiConfig("http://127.0.0.1:${server.address.port}/"), session)
        val groups = database.groupDao()
        val expenses = database.expenseDao()
        val payments = database.settlementDao()
        val outbox = Outbox(database.pendingOperationDao(), groups, expenses, payments, session)
        val refresher = CacheRefresher(
            GroupRemoteDataSource(client), ExpenseRemoteDataSource(client), SettlementRemoteDataSource(client), groups, expenses, payments, outbox
        )
        val nothing = object : SyncTrigger { override fun requestSync() {} }
        val repository = SettlementRepositoryImpl(payments, LocalLedger(groups, expenses, payments, session, outbox, nothing))
        try {
            PaymentAnswers(repository, refresher).answer("g", "p", hasArrived) to outbox.runnable("me").map { it.type }
        } finally {
            client.close()
            server.stop(0)
            database.close()
        }
    }

    @Test
    fun theTwoButtonsDoTheSameAsTheApp() {
        assertEquals(PaymentAnswer.DONE to listOf("CONFIRM_SETTLEMENT"), answer(isPending = true, hasArrived = true))
        assertEquals(PaymentAnswer.DONE to listOf("DELETE_SETTLEMENT"), answer(isPending = true, hasArrived = false))
    }

    @Test
    fun anOldNotificationDoesNotUndoWhatWasAnsweredElsewhere() {
        assertEquals(PaymentAnswer.ALREADY_ANSWERED to emptyList(), answer(isPending = false, hasArrived = false))
        assertEquals(PaymentAnswer.FAILED to emptyList(), answer(isPending = true, hasArrived = false, isServerThere = false))
    }
}
