package com.jrb.divishare.data.datasource.local.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "settlement_table",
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
data class SettlementEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amountCents: Long,
    val method: String,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val syncState: Int = SyncStates.SYNCED,
    // Whoever is paid has still to confirm it: until then it does not count
    @ColumnInfo(defaultValue = "0") val isPending: Boolean = false,
    // The day everything it went with was paid in full
    val closedAt: Long? = null
)