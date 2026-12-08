package com.jrb.divishare.data.datasource.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** What a queued change does to the server; the payload is the request body it will send. */
enum class OperationType {
    CREATE_GROUP, UPDATE_GROUP, ADD_MEMBERS,
    CREATE_EXPENSE, UPDATE_EXPENSE, DELETE_EXPENSE, UPLOAD_RECEIPT,
    CREATE_SETTLEMENT, DELETE_SETTLEMENT
}

object OperationStates {
    /** Waiting its turn: it can still be changed or cancelled. */
    const val PENDING = 0
    const val FAILED = 1
    /** On its way to the server: it can no longer be changed. */
    const val SENDING = 2
}

/**
 * A change made on the device that the server does not have yet. Operations are sent in the order of [id] and
 * belong to the account that made them, so another account signing in never sends them.
 */
@Entity(
    tableName = "pending_operation_table",
    indices = [Index("userId"), Index("entityId")]
)
data class PendingOperationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val type: String,
    // The row the change is about: a group, an expense or a settlement
    val entityId: String,
    val groupId: String,
    val payload: String,
    val createdAt: Long,
    val attempts: Int = 0,
    val state: Int = OperationStates.PENDING,
    val lastError: String? = null
)
