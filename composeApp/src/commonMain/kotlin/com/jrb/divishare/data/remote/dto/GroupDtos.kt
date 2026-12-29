package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

/** What the server sends over the live connection: this group has news. */
@Serializable
data class LiveNoticeDto(
    val type: String,
    val groupId: String
)

@Serializable
data class GroupDto(
    val id: String,
    val name: String,
    val currency: String,
    val icon: String,
    val createdById: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    // Changes when anything of the group does. Null with an older server
    val revision: String? = null,
    val isArchived: Boolean = false,
    val members: List<GroupMemberDto> = emptyList()
)

@Serializable
data class GroupMemberDto(
    val id: String,
    val groupId: String,
    val userId: String? = null,
    val name: String,
    val accountDeleted: Boolean = false,
    val leftAt: Long? = null,
    val avatarUrl: String? = null,
    val weight: Double = 1.0,
    val reviewsPayments: Boolean = false,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
data class CreateMemberRequestDto(
    val userId: String?,
    val name: String,
    // Chosen here so what is queued while offline already points at the member the server will have
    val id: String? = null,
    val weight: Double? = null
)

@Serializable
data class CreateGroupRequestDto(
    val id: String,
    val name: String,
    val currency: String,
    val icon: String,
    val createdAt: Long,
    val initialMembers: List<CreateMemberRequestDto>
)

@Serializable
data class UpdateGroupRequestDto(
    val name: String,
    val icon: String,
    // The usual split: member id -> weight. Null leaves it as it was
    val weights: Map<String, Double>? = null
)

@Serializable
data class ArchiveGroupRequestDto(val isArchived: Boolean)

@Serializable
data class PaymentReviewRequestDto(val reviewsPayments: Boolean)

@Serializable
data class AddGroupMembersRequestDto(
    val members: List<CreateMemberRequestDto>
)

@Serializable
data class InvitationDto(
    val code: String,
    val expiresAt: Long,
    val maxUses: Int,
    val uses: Int
)

@Serializable
data class CreateInvitationRequestDto(
    val maxUses: Int
)

@Serializable
data class InvitationPreviewDto(
    val groupId: String,
    val groupName: String,
    val icon: String,
    val memberCount: Int,
    val claimableMembers: List<ClaimableMemberDto>
)

@Serializable
data class ClaimableMemberDto(
    val id: String,
    val name: String
)

@Serializable
data class JoinGroupRequestDto(
    val code: String,
    val claimMemberId: String? = null,
    val reviewsPayments: Boolean = false
)
