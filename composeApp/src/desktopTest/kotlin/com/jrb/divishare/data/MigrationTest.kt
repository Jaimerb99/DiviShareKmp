package com.jrb.divishare.data

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.mapper.toDomain
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** What people already have on their phones when the app is updated. */
class MigrationTest {

    private fun SQLiteConnection.run(sql: String) = prepare(sql).use { it.step() }

    @Test
    fun whoComesFrom103KeepsTheirGroupsAndWhatWasWaiting() = runBlocking {
        val file = Files.createTempDirectory("divishare").resolve("old.db").toFile()
        val schema = Json.parseToJsonElement(File("schemas").walk().first { it.name == "7.json" }.readText()).jsonObject.getValue("database").jsonObject
        BundledSQLiteDriver().open(file.absolutePath).apply {
            schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { table ->
                fun sql(text: String) = text.replace("\${TABLE_NAME}", table.getValue("tableName").jsonPrimitive.content)
                run(sql(table.getValue("createSql").jsonPrimitive.content))
                table["indices"]?.jsonArray?.forEach { run(sql(it.jsonObject.getValue("createSql").jsonPrimitive.content)) }
            }
            schema.getValue("setupQueries").jsonArray.forEach { run(it.jsonPrimitive.content) }
            run("INSERT INTO group_table (id, name, currency, icon, createdById, createdAt, updatedAt, syncState) VALUES ('g', 'Cádiz', 'EUR', 'general', 'me', 1, 1, 0)")
            run("INSERT INTO group_member_table (id, groupId, name, accountDeleted, updatedAt) VALUES ('m', 'g', 'Ana', 0, 1)")
            run("INSERT INTO expense_table (id, groupId, paidById, description, amountCents, category, createdAt, updatedAt, syncState) VALUES ('e', 'g', 'm', 'Hotel', 1000, 'travel', 1, 1, 0)")
            run("INSERT INTO pending_operation_table (userId, type, entityId, groupId, payload, createdAt, attempts, state) VALUES ('me', 'UPDATE_GROUP', 'g', 'g', '{}', 1, 0, 0)")
            run("PRAGMA user_version = 7")
            close()
        }

        val database = Room.databaseBuilder<AppDatabase>(file.absolutePath).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        assertEquals("Cádiz", database.groupDao().observeGroups().first().single().group.name)
        val group = database.groupDao().observeGroups().first().single().toDomain()
        assertEquals(1.0, group.members.single().weight)
        assertFalse(group.isArchived)
        val hotel = database.expenseDao().getExpense("e")!!.toDomain()
        assertEquals(mapOf("m" to 1000L), hotel.paidCents)
        assertEquals(emptyList(), hotel.items)
        assertEquals(1, database.pendingOperationDao().runnable("me").size)
        assertNull(database.groupDao().syncedRevision("g"))
        database.groupDao().setSyncedRevision("g", "1-1")
        database.groupDao().setSyncedRevision("gone", "1-1")
        assertEquals("1-1", database.groupDao().syncedRevision("g"))
        assertNull(database.groupDao().syncedRevision("gone"))
        database.close()
    }
}
