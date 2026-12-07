package com.jrb.divishare.data.datasource.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "group_table")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currency: String,
    val icon: String,
    val createdById: String,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val syncState: Int = SyncStates.SYNCED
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
    val updatedAt: Long
)

data class GroupWithMembers(
    @Embedded val group: GroupEntity,
    @Relation(parentColumn = "id", entityColumn = "groupId")
    val members: List<GroupMemberEntity>
)