package com.jrb.divishare.domain.model

data class Invitation(
    val code: String,
    val expiresAt: Long,
    val maxUses: Int,
    val uses: Int
) {
    val remainingUses: Int get() = (maxUses - uses).coerceAtLeast(0)
}

// What someone sees before joining: the group and the members they could take over
data class InvitationPreview(
    val groupId: String,
    val groupName: String,
    val icon: String,
    val memberCount: Int,
    val claimableMembers: List<ClaimableMember>
)

data class ClaimableMember(
    val id: String,
    val name: String
)

const val MAX_INVITATION_USES = 12
const val INVITATION_CODE_LENGTH = 8
