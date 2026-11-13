package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.Profile

interface GroupRepository {

    suspend fun getMyGroups(userId: String): DiviResult<List<Group>>

    suspend fun createGroup(
        name: String,
        currency: String,
        type: String,
        inviteCode: String,
        creatorUserId: String,
        participants: List<Profile>
    ): DiviResult<Group>

    suspend fun getGroupBalances(groupId: Int): DiviResult<List<GroupBalance>>

    suspend fun getGroupById(id: Int): DiviResult<Group>

    suspend fun getGroupMembers(groupId: Int): DiviResult<List<Profile>>
}