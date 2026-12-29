package com.jrb.divishare.domain.model

const val DEFAULT_GROUP_ICON = "general"

data class Group(
    val id: String,
    val name: String,
    val currency: String,
    val icon: String,
    val createdById: String,
    val createdAt: Long,
    val updatedAt: Long,
    val members: List<GroupMember> = emptyList(),
    val syncState: SyncState = SyncState.SYNCED,
    // Put away by whoever uses the app: the others go on seeing it in their list
    val isArchived: Boolean = false
) {
    /** The parts are not all the same, so there is a usual split to offer. */
    val hasUsualSplit: Boolean get() = members.filter { !it.hasLeft }.map { it.weight }.distinct().size > 1

    fun memberOf(userId: String): GroupMember? = members.firstOrNull { it.userId == userId }

    // Someone without an account is represented by the creator of the group
    private fun canActFor(memberId: String, userId: String?): Boolean {
        val member = members.firstOrNull { it.id == memberId } ?: return false
        return userId != null && (member.userId == userId || (member.isGhost && createdById == userId))
    }

    // Same rules as the server: the payer or the receiver registers a payment; only the receiver waives it
    fun canMarkPaid(transfer: Transfer, userId: String?): Boolean =
        canActFor(transfer.fromMemberId, userId) || canActFor(transfer.toMemberId, userId)

    fun canWaive(transfer: Transfer, userId: String?): Boolean = canActFor(transfer.toMemberId, userId)

    /** Who is paid wants to see the money before the payment counts, and it is not them who registers it. */
    fun mustConfirm(receiverId: String, userId: String?): Boolean =
        members.firstOrNull { it.id == receiverId }?.reviewsPayments == true && !canActFor(receiverId, userId)

    // When the last registered person leaves, the group is deleted
    fun isLastRegisteredMember(userId: String?): Boolean =
        userId != null && members.count { !it.isGhost } == 1 && memberOf(userId) != null
}

data class GroupMember(
    val id: String,
    val groupId: String,
    val userId: String?,
    val name: String,
    val accountDeleted: Boolean = false,
    val leftAt: Long? = null,
    val avatarUrl: String? = null,
    // Their part of the usual split: 60 and 40, or 2 for a family and 1 for each of the others
    val weight: Double = 1.0,
    // Confirms the payments that others say they have made to them
    val reviewsPayments: Boolean = false
) {
    val isGhost: Boolean get() = userId == null
    val hasLeft: Boolean get() = leftAt != null

    // Registered people keep the color they have in the rest of the app (their account id)
    val avatarKey: String get() = userId ?: id

    // Claiming a former member renames it to "Account (Previous)"; the previous name is optional to show
    val displayName: String get() = splitName().first
    val previousName: String? get() = splitName().second

    private fun splitName(): Pair<String, String?> {
        val open = name.indexOf(PREVIOUS_NAME_OPEN)
        if (open <= 0 || !name.endsWith(PREVIOUS_NAME_CLOSE)) return name to null
        val previous = name.substring(open + PREVIOUS_NAME_OPEN.length, name.length - PREVIOUS_NAME_CLOSE.length)
        return name.substring(0, open) to previous.ifBlank { null }
    }
}

private const val PREVIOUS_NAME_OPEN = " ("
private const val PREVIOUS_NAME_CLOSE = ")"

data class NewMember(
    val userId: String?,
    val name: String
)