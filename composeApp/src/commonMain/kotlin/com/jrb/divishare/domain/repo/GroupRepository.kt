package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.ImportedEntries
import com.jrb.divishare.domain.model.Invitation
import com.jrb.divishare.domain.model.InvitationPreview
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.RecurringExpense
import kotlinx.coroutines.flow.Flow

interface GroupRepository {

    fun observeGroups(): Flow<List<Group>>

    fun observeGroup(groupId: String): Flow<Group?>

    suspend fun refreshGroups(): DiviResult<Unit>

    /** The group with its expenses and payments, if they have changed. [evenIfSame] asks for them anyway. */
    suspend fun refreshGroup(groupId: String, evenIfSame: Boolean = false): DiviResult<Unit>

    /** Returns the id generated for the new group. */
    suspend fun createGroup(
        name: String,
        currency: String,
        icon: String,
        members: List<NewMember>
    ): DiviResult<String>

    /**
     * A new group with everything it had in another app. [entries] gets the id of the group and those of its members: whoever
     * brings it first, and then [others] in their order. Returns the id of the group.
     */
    suspend fun importGroup(
        name: String,
        currency: String,
        icon: String,
        others: List<NewMember>,
        entries: (groupId: String, memberIds: List<String>) -> ImportedEntries
    ): DiviResult<String>

    suspend fun updateGroup(groupId: String, name: String, icon: String): DiviResult<Unit>

    /** The usual split: the part of each member, by id. */
    suspend fun setWeights(groupId: String, weights: Map<String, Double>): DiviResult<Unit>

    /** Whether whoever does it wants to confirm the payments that others say they have made to them. */
    suspend fun setReviewsPayments(groupId: String, reviews: Boolean): DiviResult<Unit>

    /** Puts the group away from the list, or brings it back. Only for whoever does it. */
    suspend fun setArchived(groupId: String, isArchived: Boolean): DiviResult<Unit>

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
    suspend fun joinGroup(code: String, claimMemberId: String?, reviewsPayments: Boolean): DiviResult<String>

    /** Tells somebody of the group what they owe to whoever asks. */
    suspend fun remind(groupId: String, memberId: String): DiviResult<Unit>

    /** What is added again by itself in the group. Only the server knows it. */
    suspend fun fetchRecurring(groupId: String): DiviResult<List<RecurringExpense>>

    suspend fun stopRecurring(id: String): DiviResult<Unit>
}
