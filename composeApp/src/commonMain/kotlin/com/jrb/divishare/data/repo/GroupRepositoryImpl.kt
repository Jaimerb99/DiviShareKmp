package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.dto.CreateInvitationRequestDto
import com.jrb.divishare.data.remote.dto.JoinGroupRequestDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.Invitation
import com.jrb.divishare.domain.model.InvitationPreview
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.utils.generateUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GroupRepositoryImpl(
    private val remote: GroupRemoteDataSource,
    private val groupDao: GroupDao,
    private val session: SessionLocalDataSource,
    private val ledger: LocalLedger,
    private val uploader: LocalDataUploader,
    private val refresher: CacheRefresher,
    private val trigger: SyncTrigger
) : GroupRepository {

    override fun observeGroups(): Flow<List<Group>> =
        groupDao.observeGroups().map { groups -> groups.map { it.toDomain() } }

    override fun observeGroup(groupId: String): Flow<Group?> =
        groupDao.observeGroup(groupId).map { it?.toDomain() }

    // Whatever was changed offline is sent too, now that the app is asking for news from the server
    override suspend fun refreshGroups(): DiviResult<Unit> = session.unlessLocal(uploader) {
        trigger.requestSync()
        refresher.refreshGroups()
    }

    override suspend fun createGroup(
        name: String,
        currency: String,
        icon: String,
        members: List<NewMember>
    ): DiviResult<String> {
        val groupId = generateUuid()
        ledger.createGroup(groupId, name, currency, icon, members)
        return DiviResult.Success(groupId)
    }

    override suspend fun updateGroup(groupId: String, name: String, icon: String): DiviResult<Unit> =
        DiviResult.Success(ledger.updateGroup(groupId, name, icon))

    override suspend fun addMembers(groupId: String, members: List<NewMember>): DiviResult<Unit> =
        DiviResult.Success(ledger.addMembers(groupId, members))

    override suspend fun removeMember(groupId: String, memberId: String): DiviResult<Unit> =
        session.activatedOnly { write { remote.removeMember(groupId, memberId) } }

    override suspend fun leaveGroup(groupId: String): DiviResult<Unit> =
        session.activatedOnly { write { remote.leaveGroup(groupId) } }

    override suspend fun createInvitation(groupId: String, maxUses: Int): DiviResult<Invitation> =
        session.activatedOnly {
            safeApiCall { remote.createInvitation(groupId, CreateInvitationRequestDto(maxUses)).toDomain() }
        }

    override suspend fun getInvitation(groupId: String): DiviResult<Invitation> =
        session.activatedOnly { safeApiCall { remote.getInvitation(groupId).toDomain() } }

    override suspend fun previewInvitation(code: String): DiviResult<InvitationPreview> =
        session.activatedOnly { safeApiCall { remote.previewInvitation(code).toDomain() } }

    override suspend fun fetchBalance(groupId: String): DiviResult<GroupBalance> =
        session.activatedOnly { safeApiCall { remote.getBalance(groupId).toDomain() } }

    override suspend fun joinGroup(code: String, claimMemberId: String?): DiviResult<String> =
        session.activatedOnly {
            safeApiCall { remote.joinGroup(JoinGroupRequestDto(code, claimMemberId)).id }
                .also { if (it is DiviResult.Success) refreshGroups() }
        }

    // A failed refresh after a successful write is not an error: the cache catches up on the next one
    private suspend fun write(block: suspend () -> Unit): DiviResult<Unit> =
        safeApiCall(block).also { if (it is DiviResult.Success) refreshGroups() }
}