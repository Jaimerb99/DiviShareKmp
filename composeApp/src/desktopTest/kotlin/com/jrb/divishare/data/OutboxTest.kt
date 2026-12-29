package com.jrb.divishare.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.db.entity.OperationType
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.sync.Outbox
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The queue of changes made without a connection, with a real database. */
class OutboxTest {

    private fun withOutbox(block: suspend (Outbox) -> Unit) = runBlocking {
        val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        val folder = Files.createTempDirectory("divishare").toFile()
        val session = SessionLocalDataSource(createDataStore { folder.resolve("test.preferences_pb").absolutePath })
        session.saveSession(Session("me", "me@test.com", "access", "refresh"))
        block(Outbox(database.pendingOperationDao(), database.groupDao(), database.expenseDao(), database.settlementDao(), session))
        database.close()
    }

    private suspend fun Outbox.types() = runnable("me").map { it.type }

    @Test
    fun whatWasNeverSentIsRewrittenAndCancelled() = withOutbox { outbox ->
        outbox.enqueue(OperationType.CREATE_EXPENSE, "e", "g", "first")

        assertTrue(outbox.amend(OperationType.CREATE_EXPENSE, "e") { "second" })
        assertEquals("second", outbox.runnable("me").single().payload)
        assertTrue(outbox.cancelWaiting("e", OperationType.CREATE_EXPENSE))
        assertEquals(emptyList(), outbox.types())
    }

    @Test
    fun aCreationThatWasTriedMayBeOnTheServerAlready() = withOutbox { outbox ->
        outbox.enqueue(OperationType.CREATE_EXPENSE, "e", "g", "first")
        // The answer never came: nobody knows whether it got there
        outbox.recordAttempt(outbox.runnable("me").single())

        // The edit goes as another change, because the server would take a second creation for the same one
        assertFalse(outbox.amend(OperationType.CREATE_EXPENSE, "e") { "second" })
        // And deleting it has to be told to the server, or it would come back
        assertFalse(outbox.cancelWaiting("e", OperationType.CREATE_EXPENSE))
    }

    @Test
    fun anEditThatWasTriedCanStillBeRewritten() = withOutbox { outbox ->
        outbox.enqueue(OperationType.UPDATE_EXPENSE, "e", "g", "first")
        outbox.recordAttempt(outbox.runnable("me").single())

        assertTrue(outbox.amend(OperationType.UPDATE_EXPENSE, "e") { "second" })
        assertEquals(listOf("UPDATE_EXPENSE"), outbox.types())
    }

    @Test
    fun whatIsSentIsTheLastThatWasWritten() = withOutbox { outbox ->
        outbox.enqueue(OperationType.UPDATE_EXPENSE, "e", "g", "first")
        val looked = outbox.runnable("me").single()
        outbox.amend(OperationType.UPDATE_EXPENSE, "e") { "second" }

        assertEquals("second", outbox.take(looked)?.payload)
        // On its way already: the next edit is another change
        assertFalse(outbox.amend(OperationType.UPDATE_EXPENSE, "e") { "third" })
    }

    @Test
    fun whatIsCancelledWhileTheQueueIsBeingSentIsNotSent() = withOutbox { outbox ->
        outbox.enqueue(OperationType.CREATE_EXPENSE, "e", "g", "first")
        val looked = outbox.runnable("me").single()
        outbox.cancelWaiting("e", OperationType.CREATE_EXPENSE)

        assertNull(outbox.take(looked))
    }

    @Test
    fun anEditedExpenseGoesBehindWhoeverWasAddedAfterIt() = withOutbox { outbox ->
        outbox.enqueue(OperationType.CREATE_EXPENSE, "e", "g", "first")
        outbox.enqueue(OperationType.ADD_MEMBERS, "g", "g", "somebody")
        outbox.amend(OperationType.CREATE_EXPENSE, "e") { "with somebody" }
        outbox.moveToEnd(OperationType.CREATE_EXPENSE, "e")

        assertEquals(listOf("ADD_MEMBERS", "CREATE_EXPENSE"), outbox.types())
        assertEquals("with somebody", outbox.runnable("me").last().payload)
    }
}
