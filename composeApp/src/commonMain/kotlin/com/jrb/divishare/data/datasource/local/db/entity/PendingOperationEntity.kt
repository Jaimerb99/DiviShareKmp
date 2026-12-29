package com.jrb.divishare.data.datasource.local.db.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** What a queued change does to the server; the payload is the request body it will send. */
enum class OperationType {
    CREATE_GROUP, UPDATE_GROUP, ADD_MEMBERS, ARCHIVE_GROUP, REVIEW_PAYMENTS,
    CREATE_EXPENSE, UPDATE_EXPENSE, DELETE_EXPENSE, UPLOAD_RECEIPT,
    CREATE_SETTLEMENT, CONFIRM_SETTLEMENT, DELETE_SETTLEMENT;

    /** The server refuses a second one with the same id (409), which is how it says that it has it already. */
    val isCreation: Boolean get() = this == CREATE_GROUP || this == CREATE_EXPENSE || this == CREATE_SETTLEMENT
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
