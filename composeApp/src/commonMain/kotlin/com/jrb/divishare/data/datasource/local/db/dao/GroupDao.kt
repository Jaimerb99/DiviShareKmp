package com.jrb.divishare.data.datasource.local.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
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

    @Query("UPDATE group_table SET isArchived = :isArchived, syncState = :syncState WHERE id = :groupId")
    suspend fun setArchived(groupId: String, isArchived: Boolean, syncState: Int)

    @Query("UPDATE group_member_table SET weight = :weight WHERE id = :memberId")
    suspend fun setWeight(memberId: String, weight: Double)

    @Query("UPDATE group_member_table SET reviewsPayments = :reviews WHERE groupId = :groupId AND userId = :userId")
    suspend fun setReviewsPayments(groupId: String, userId: String, reviews: Boolean)

    @Query("SELECT id FROM group_table")
    suspend fun ids(): List<String>

    @Query("SELECT revision FROM synced_group_table WHERE groupId = :groupId")
    suspend fun syncedRevision(groupId: String): String?

    // Nothing when the group has gone meanwhile
    @Query("INSERT OR REPLACE INTO synced_group_table (groupId, revision) SELECT id, :revision FROM group_table WHERE id = :groupId")
    suspend fun setSyncedRevision(groupId: String, revision: String)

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
        // One that is not on the device any more (signing out empties it) has nothing to protect
        val kept = protectedIds intersect ids().toSet()
        val fresh = groups.filter { it.id !in kept }
        val freshIds = fresh.map { it.id }
        deleteGroupsNotIn(freshIds + kept)
        upsertGroups(fresh)
        deleteMembersOf(freshIds)
        upsertMembers(members.filter { it.groupId in freshIds })
    }
}