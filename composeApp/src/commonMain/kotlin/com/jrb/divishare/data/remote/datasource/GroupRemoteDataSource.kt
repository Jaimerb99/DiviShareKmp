package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.dto.AddGroupMembersRequestDto
import com.jrb.divishare.data.remote.dto.ArchiveGroupRequestDto
import com.jrb.divishare.data.remote.dto.BalanceDto
import com.jrb.divishare.data.remote.dto.CreateGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateInvitationRequestDto
import com.jrb.divishare.data.remote.dto.GroupDto
import com.jrb.divishare.data.remote.dto.InvitationDto
import com.jrb.divishare.data.remote.dto.InvitationPreviewDto
import com.jrb.divishare.data.remote.dto.JoinGroupRequestDto
import com.jrb.divishare.data.remote.dto.PaymentReviewRequestDto
import com.jrb.divishare.data.remote.dto.RecurringExpenseDto
import com.jrb.divishare.data.remote.dto.RemindRequestDto
import com.jrb.divishare.data.remote.dto.UpdateGroupRequestDto
import com.jrb.divishare.data.remote.ensureSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class GroupRemoteDataSource(private val client: HttpClient) {

    suspend fun getGroups(): List<GroupDto> =
        client.get(ApiRoutes.GROUPS).ensureSuccess().body()

    suspend fun createGroup(request: CreateGroupRequestDto) {
        client.post(ApiRoutes.GROUPS) { setBody(request) }.ensureSuccess()
    }

    suspend fun updateGroup(groupId: String, request: UpdateGroupRequestDto) {
        client.put(ApiRoutes.group(groupId)) { setBody(request) }.ensureSuccess()
    }

    suspend fun setPaymentReview(groupId: String, request: PaymentReviewRequestDto) {
        client.put(ApiRoutes.groupPaymentReview(groupId)) { setBody(request) }.ensureSuccess()
    }

    suspend fun setArchived(groupId: String, request: ArchiveGroupRequestDto) {
        client.put(ApiRoutes.groupArchived(groupId)) { setBody(request) }.ensureSuccess()
    }

    suspend fun addMembers(groupId: String, request: AddGroupMembersRequestDto) {
        client.post(ApiRoutes.groupMembers(groupId)) { setBody(request) }.ensureSuccess()
    }

    suspend fun removeMember(groupId: String, memberId: String) {
        client.delete(ApiRoutes.groupMember(groupId, memberId)).ensureSuccess()
    }

    suspend fun leaveGroup(groupId: String) {
        client.post(ApiRoutes.groupLeave(groupId)).ensureSuccess()
    }

    suspend fun createInvitation(groupId: String, request: CreateInvitationRequestDto): InvitationDto =
        client.post(ApiRoutes.groupInvitation(groupId)) { setBody(request) }.ensureSuccess().body()

    suspend fun getInvitation(groupId: String): InvitationDto =
        client.get(ApiRoutes.groupInvitation(groupId)).ensureSuccess().body()

    suspend fun previewInvitation(code: String): InvitationPreviewDto =
        client.get(ApiRoutes.groupJoinPreview(code)).ensureSuccess().body()

    suspend fun getBalance(groupId: String): BalanceDto =
        client.get(ApiRoutes.groupBalance(groupId)).ensureSuccess().body()

    suspend fun remind(groupId: String, memberId: String) {
        client.post(ApiRoutes.groupReminders(groupId)) { setBody(RemindRequestDto(memberId)) }.ensureSuccess()
    }

    suspend fun getRecurring(groupId: String): List<RecurringExpenseDto> =
        client.get(ApiRoutes.groupRecurring(groupId)).ensureSuccess().body()

    suspend fun stopRecurring(id: String) {
        client.delete(ApiRoutes.recurring(id)).ensureSuccess()
    }

    suspend fun joinGroup(request: JoinGroupRequestDto): GroupDto =
        client.post(ApiRoutes.GROUPS_JOIN) { setBody(request) }.ensureSuccess().body()
}
