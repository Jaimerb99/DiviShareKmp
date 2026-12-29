package com.jrb.divishare.data.datasource.local.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

@Entity(
    tableName = "expense_table",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val paidById: String,
    val description: String,
    val amountCents: Long,
    val category: String,
    val receiptUrl: String?,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val syncState: Int = SyncStates.SYNCED,
    // A paid-off expense that left the list: it still counts in the balances
    val archivedAt: Long? = null,
    // Several payers and the products of the ticket, as the JSON the server sends; null when there are none
    val payers: String? = null,
    val items: String? = null,
    // The day everything it went with was paid in full
    val closedAt: Long? = null
)

@Entity(
    tableName = "expense_split_table",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId")]
)
data class ExpenseSplitEntity(
    @PrimaryKey val id: String,
    val expenseId: String,
    val owedById: String,
    val amountCents: Long,
    val percentage: Double,
    val updatedAt: Long
)

data class ExpenseWithSplits(
    @Embedded val expense: ExpenseEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["expenseId"])
    val splits: List<ExpenseSplitEntity>
)