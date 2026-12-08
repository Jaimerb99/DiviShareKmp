package com.jrb.divishare.data.datasource.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.jrb.divishare.data.datasource.local.db.entity.GroupEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupMemberEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupWithMembers
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {

    @Transaction
    @Query("SELECT * FROM group_table ORDER BY createdAt DESC")
    fun observeGroups(): Flow<List<GroupWithMembers>>

    @Transaction
    @Query("SELECT * FROM group_table WHERE id = :groupId")
    fun observeGroup(groupId: String): Flow<GroupWithMembers?>

    @Upsert
    suspend fun upsertGroups(groups: List<GroupEntity>)

    @Upsert
    suspend fun upsertMembers(members: List<GroupMemberEntity>)

    @Query("DELETE FROM group_table WHERE id NOT IN (:ids)")
    suspend fun deleteGroupsNotIn(ids: List<String>)

    @Query("DELETE FROM group_member_table WHERE groupId IN (:groupIds)")
    suspend fun deleteMembersOf(groupIds: List<String>)

    @Query("UPDATE group_table SET name = :name, icon = :icon, updatedAt = :updatedAt, syncState = :syncState WHERE id = :groupId")
    suspend fun updateGroup(groupId: String, name: String, icon: String, updatedAt: Long, syncState: Int)

    @Query("UPDATE group_table SET syncState = :syncState WHERE id = :groupId")
    suspend fun setSyncState(groupId: String, syncState: Int)

    @Query("SELECT id FROM group_table")
    suspend fun ids(): List<String>

    @Query("DELETE FROM group_table")
    suspend fun deleteAll()

    // Replaces the cache atomically so observers never see a half-synced state. Groups with a change still
    // waiting to be sent are [protectedIds]: the server does not know that change yet, so what it says is skipped.
    @Transaction
    suspend fun replaceAll(
        groups: List<GroupEntity>,
        members: List<GroupMemberEntity>,
        protectedIds: Set<String> = emptySet()
    ) {
        val fresh = groups.filter { it.id !in protectedIds }
        val freshIds = fresh.map { it.id }
        deleteGroupsNotIn(freshIds + protectedIds)
        upsertGroups(fresh)
        deleteMembersOf(freshIds)
        upsertMembers(members.filter { it.groupId in freshIds })
    }
}