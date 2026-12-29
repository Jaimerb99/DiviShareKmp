package com.jrb.divishare.data.datasource.local.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

@Entity(tableName = "group_table")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currency: String,
    val icon: String,
    val createdById: String,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val syncState: Int = SyncStates.SYNCED,
    // Put away from the list by whoever uses this device
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false
)

@Entity(
    tableName = "group_member_table",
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
data class GroupMemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val userId: String?,
    val name: String,
    val accountDeleted: Boolean,
    val leftAt: Long?,
    val avatarUrl: String?,
    val updatedAt: Long,
    // Their part of the usual split of the group
    @ColumnInfo(defaultValue = "1") val weight: Double = 1.0,
    // Confirms the payments that others say they have made to them
    @ColumnInfo(defaultValue = "0") val reviewsPayments: Boolean = false
)

data class GroupWithMembers(
    @Embedded val group: GroupEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["groupId"])
    val members: List<GroupMemberEntity>
)

/** How the group was on the server when its expenses and payments were last brought here: while it is the same, they are good. */
@Entity(
    tableName = "synced_group_table",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SyncedGroupEntity(
    @PrimaryKey val groupId: String,
    val revision: String
)
