package com.jrb.divishare.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.db.entity.GroupMemberEntity
import com.jrb.divishare.data.datasource.local.db.entity.PendingOperationEntity
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.remote.dto.ArchiveGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.CreateGroupRequestDto
import com.jrb.divishare.data.remote.dto.UpdateGroupRequestDto
import com.jrb.divishare.data.repo.LocalLedger
import com.jrb.divishare.data.sync.Outbox
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.NewSplit
import com.jrb.divishare.domain.model.PaymentOutcome
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/** The usual split and the archive, made without a connection: what is on the device and what waits to be sent. */
class GroupHabitsTest {

    private class Device(val database: AppDatabase, val outbox: Outbox, val ledger: LocalLedger) {
        suspend fun group(): Group = database.groupDao().observeGroups().first().single().toDomain()
        suspend fun waiting(): List<PendingOperationEntity> = outbox.runnable("me")
        suspend fun id(name: String) = group().members.single { it.name == name }.id

        /** As if everything had reached the server. */
        suspend fun sendAll() = waiting().forEach { outbox.complete(it) }
    }

    private fun withGroup(block: suspend Device.() -> Unit) = runBlocking {
        val database = Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val folder = Files.createTempDirectory("divishare").toFile()
        val session = SessionLocalDataSource(createDataStore { folder.resolve("test.preferences_pb").absolutePath })
        session.saveSession(Session("me", "me@test.com", "access", "refresh"))
        val outbox = Outbox(database.pendingOperationDao(), database.groupDao(), database.expenseDao(), database.settlementDao(), session)
        val trigger = object : SyncTrigger { override fun requestSync() = Unit }
        val ledger = LocalLedger(database.groupDao(), database.expenseDao(), database.settlementDao(), session, outbox, trigger)
        ledger.createGroup("g", "Flat", "EUR", "general", listOf(NewMember(null, "Ana"), NewMember(null, "Luis")))
        Device(database, outbox, ledger).block()
        database.close()
    }

    @Test
    fun aGroupThatWasNeverSentIsCreatedWithItsUsualSplit() = withGroup {
        ledger.setWeights("g", mapOf(id("Ana") to 60.0, id("Luis") to 40.0))

        val request = Json.decodeFromString(CreateGroupRequestDto.serializer(), waiting().single().payload)
        assertEquals(mapOf("Ana" to 60.0, "Luis" to 40.0), request.initialMembers.filter { it.name.isNotEmpty() }.associate { it.name to it.weight })
        assertTrue(group().hasUsualSplit)
    }

    @Test
    fun theNameAndTheUsualSplitDoNotEraseEachOther() = withGroup {
        sendAll()
        val weights = mapOf(id("Ana") to 60.0, id("Luis") to 40.0)
        ledger.updateGroup("g", "Beach", "sun")
        ledger.setWeights("g", weights)
        ledger.updateGroup("g", "Mountain", "sun")

        assertEquals(UpdateGroupRequestDto("Mountain", "sun", weights), Json.decodeFromString(UpdateGroupRequestDto.serializer(), waiting().single().payload))
    }

    @Test
    fun whoeverComesLaterHasAPartLikeTheSmallestOne() = withGroup {
        ledger.setWeights("g", group().members.associate { it.id to if (it.name == "Ana") 60.0 else 40.0 })
        sendAll()
        ledger.addMembers("g", listOf(NewMember(null, "Eva")))
        // A split that includes her goes behind her
        ledger.setWeights("g", mapOf(id("Eva") to 20.0))

        assertEquals(20.0, group().members.single { it.name == "Eva" }.weight)
        assertEquals(listOf("ADD_MEMBERS", "UPDATE_GROUP"), waiting().map { it.type })
        assertTrue("40.0" in waiting().first().payload)
    }

    @Test
    fun changingOnesMindAboutTheArchiveSendsOnlyTheLastThing() = withGroup {
        sendAll()
        ledger.setArchived("g", true)
        assertTrue(group().isArchived)
        ledger.setArchived("g", false)

        assertEquals(false, group().isArchived)
        assertEquals(ArchiveGroupRequestDto(false), Json.decodeFromString(ArchiveGroupRequestDto.serializer(), waiting().single().payload))
    }

    @Test
    fun whoeverEditsAnExpenseThatSomebodyDeletedIsTold() = withGroup {
        val ana = id("Ana")
        val splits = listOf(NewSplit(ana, 1_000, 100.0))
        ledger.createExpense(NewExpense("g", ana, "Dinner", 1_000, category = "general", splits = splits))
        sendAll()
        val expense = database.expenseDao().observeExpenses("g").first().single().expense.id
        val changes = ExpenseChanges(ana, "Lunch", 1_000, "general", splits, receiptUrl = null)
        assertNull(ledger.updateExpense(expense, "g", changes))
        sendAll()

        database.expenseDao().delete(expense)
        assertEquals(DiviError.ExpenseGone, ledger.updateExpense(expense, "g", changes))
        assertEquals(emptyList(), waiting())
    }

    @Test
    fun anExpenseTheServerRefusedIsCorrectedByEditingIt() = withGroup {
        sendAll()
        val ana = id("Ana")
        val withLuis = listOf(NewSplit(ana, 500, 50.0), NewSplit(id("Luis"), 500, 50.0))
        val alone = listOf(NewSplit(ana, 1_000, 100.0))
        ledger.createExpense(NewExpense("g", ana, "Dinner", 1_000, category = "general", splits = withLuis))
        // Luis was taken out of the group meanwhile
        outbox.fail(waiting().single(), "no")
        val expense = database.expenseDao().observeExpenses("g").first().single().expense.id
        ledger.updateExpense(expense, "g", ExpenseChanges(ana, "Dinner", 1_000, "general", alone, receiptUrl = null))

        val sent = waiting().single()
        assertEquals("CREATE_EXPENSE", sent.type)
        assertEquals(listOf(ana), Json.decodeFromString(CreateExpenseRequestDto.serializer(), sent.payload).splits.map { it.owedById })

        // And deleting one that was refused leaves nothing behind
        outbox.fail(sent, "no")
        ledger.deleteExpense(expense)
        assertEquals(emptyList(), waiting())
        assertEquals(emptySet(), outbox.protectedIds())
    }

    private suspend fun Device.dinnerForTwo(cents: Long = 1_000) =
        ledger.createExpense(NewExpense("g", ownId(), "Dinner", cents * 2, category = "general", splits = listOf(NewSplit(ownId(), cents, 50.0), NewSplit(id("Ana"), cents, 50.0))))

    private suspend fun Device.ownId() = group().members.single { it.userId == "me" }.id
    private suspend fun Device.expenses() = database.expenseDao().getExpensesOf("g").map { it.toDomain() }
    private suspend fun Device.payments() = database.settlementDao().getSettlementsOf("g").map { it.toDomain() }

    @Test
    fun whatIsPaidIsClosedWithoutAConnectionAndOpensAgainWhenThePaymentIsUndone() = withGroup {
        dinnerForTwo()
        assertEquals(PaymentOutcome.NOTED, ledger.createSettlement(NewSettlement("g", id("Ana"), ownId(), 400, "PAID")))
        assertEquals(PaymentOutcome.ACCOUNT_CLOSED, ledger.createSettlement(NewSettlement("g", id("Ana"), ownId(), 600, "PAID")))
        val day = payments().maxOf { it.createdAt }
        assertEquals(setOf<Long?>(day), (expenses().map { it.closedAt } + payments().map { it.closedAt }).toSet())

        val closed = expenses().single()
        val changes = ExpenseChanges(ownId(), "Other", 100, "general", listOf(NewSplit(id("Ana"), 100, 100.0)), receiptUrl = null)
        assertEquals(DiviError.ExpenseClosed, ledger.updateExpense(closed.id, "g", changes))

        // Another expense is another account
        dinnerForTwo(300)
        assertEquals(1, expenses().count { it.isClosed })
        ledger.deleteSettlement(payments().first().id)
        assertEquals(0, expenses().count { it.isClosed })
        assertEquals(listOf<Long?>(null), payments().map { it.closedAt })
    }

    @Test
    fun aPaymentToWhoeverChecksThemWaitsForThem() = withGroup {
        dinnerForTwo()
        sendAll()
        val eva = GroupMemberEntity("eva", "g", "user-eva", "Eva", false, null, null, 0, reviewsPayments = true)
        database.groupDao().upsertMembers(listOf(eva))
        assertEquals(PaymentOutcome.TO_CONFIRM, ledger.createSettlement(NewSettlement("g", ownId(), "eva", 500, "PAID")))
        assertTrue(payments().single().isPending)
        sendAll()

        // From the side of whoever receives it
        assertEquals(PaymentOutcome.NOTED, ledger.confirmSettlement(payments().single().id))
        assertEquals("CONFIRM_SETTLEMENT", waiting().single().type)
        assertEquals(false, payments().single().isPending)
        // Changing their mind before it is sent, only the last thing they said is
        ledger.deleteSettlement(payments().single().id)
        assertEquals(listOf("DELETE_SETTLEMENT"), waiting().map { it.type })
    }

    @Test
    fun checkingThePaymentsIsSaidOnce() = withGroup {
        sendAll()
        ledger.setReviewsPayments("g", true)
        ledger.setReviewsPayments("g", false)
        ledger.setReviewsPayments("g", true)
        assertEquals("""{"reviewsPayments":true}""", waiting().single().payload)
        assertEquals(listOf("me"), group().members.filter { it.reviewsPayments }.map { it.userId })
    }
}
