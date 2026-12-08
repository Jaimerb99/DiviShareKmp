package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.Invitation
import com.jrb.divishare.domain.model.InvitationPreview
import com.jrb.divishare.domain.model.NewMember
import kotlinx.coroutines.flow.Flow

interface GroupRepository {

    fun observeGroups(): Flow<List<Group>>

    fun observeGroup(groupId: String): Flow<Group?>

    suspend fun refreshGroups(): DiviResult<Unit>

    /** Returns the id generated for the new group. */
    suspend fun createGroup(
        name: String,
        currency: String,
        icon: String,
        members: List<NewMember>
    ): DiviResult<String>

    suspend fun updateGroup(groupId: String, name: String, icon: String): DiviResult<Unit>

    suspend fun addMembers(groupId: String, members: List<NewMember>): DiviResult<Unit>

    suspend fun removeMember(groupId: String, memberId: String): DiviResult<Unit>

    /** The caller stays in the group as a former member that keeps its records. */
    suspend fun leaveGroup(groupId: String): DiviResult<Unit>

    /** Creates a code that replaces the previous one of the group. */
    suspend fun createInvitation(groupId: String, maxUses: Int): DiviResult<Invitation>

    suspend fun getInvitation(groupId: String): DiviResult<Invitation>

    /** Shows what the code opens without using it. */
    suspend fun previewInvitation(code: String): DiviResult<InvitationPreview>

    /** Balance computed by the server, to contrast the one computed on the device. */
    suspend fun fetchBalance(groupId: String): DiviResult<GroupBalance>

    /** Returns the id of the joined group. [claimMemberId] takes over an existing former member. */
    suspend fun joinGroup(code: String, claimMemberId: String?): DiviResult<String>
}
