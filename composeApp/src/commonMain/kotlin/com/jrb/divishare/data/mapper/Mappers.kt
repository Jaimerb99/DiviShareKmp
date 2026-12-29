package com.jrb.divishare.data.mapper

import com.jrb.divishare.data.datasource.local.db.entity.ExpenseEntity
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseSplitEntity
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseWithSplits
import com.jrb.divishare.data.datasource.local.db.entity.GroupEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupMemberEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupWithMembers
import com.jrb.divishare.data.datasource.local.db.entity.SettlementEntity
import com.jrb.divishare.data.datasource.local.db.entity.SyncStates
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.dto.ActivityLogDto
import com.jrb.divishare.data.remote.dto.BalanceDto
import com.jrb.divishare.data.remote.dto.ClaimableMemberDto
import com.jrb.divishare.data.remote.dto.ExpenseDto
import com.jrb.divishare.data.remote.dto.ExpenseItemDto
import com.jrb.divishare.data.remote.dto.ExpenseSplitDto
import com.jrb.divishare.data.remote.dto.GroupDto
import com.jrb.divishare.data.remote.dto.GroupMemberDto
import com.jrb.divishare.data.remote.dto.InvitationDto
import com.jrb.divishare.data.remote.dto.InvitationPreviewDto
import com.jrb.divishare.data.remote.dto.PayerShareDto
import com.jrb.divishare.data.remote.dto.SettlementDto
import com.jrb.divishare.data.remote.dto.UserDto
import com.jrb.divishare.domain.model.ActivityChange
import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.ActivityPayment
import com.jrb.divishare.domain.model.ClaimableMember
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseSplit
import com.jrb.divishare.domain.model.Gender
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Invitation
import com.jrb.divishare.domain.model.InvitationPreview
import com.jrb.divishare.domain.model.Payer
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.SyncState
import com.jrb.divishare.domain.model.TicketItem
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.platform.deviceLanguageTag
import com.jrb.divishare.utils.toAmount
import com.jrb.divishare.utils.toCents
import kotlinx.serialization.builtins.ListSerializer

// Remote -> local

internal fun GroupDto.toEntity() = GroupEntity(
    id = id, name = name, currency = currency, icon = icon,
    createdById = createdById, createdAt = createdAt, updatedAt = updatedAt, isArchived = isArchived
)

internal fun GroupMemberDto.toEntity() = GroupMemberEntity(
    id = id, groupId = groupId, userId = userId, name = name, accountDeleted = accountDeleted,
    leftAt = leftAt, avatarUrl = avatarUrl, updatedAt = updatedAt, weight = weight, reviewsPayments = reviewsPayments
)

internal fun ExpenseDto.toDomain() = ExpenseWithSplits(toEntity(), splits.map { it.toEntity() }).toDomain()

internal fun ExpenseDto.toEntity() = ExpenseEntity(
    id = id, groupId = groupId, paidById = paidById, description = description,
    amountCents = amount.toCents(), category = category, receiptUrl = receiptUrl,
    createdAt = createdAt, updatedAt = updatedAt, archivedAt = archivedAt,
    payers = payers.payersToJson(), items = items.itemsToJson(), closedAt = closedAt
)

internal fun ExpenseSplitDto.toEntity() = ExpenseSplitEntity(
    id = id, expenseId = expenseId, owedById = owedById,
    amountCents = amount.toCents(), percentage = percentage, updatedAt = updatedAt
)

internal fun SettlementDto.toEntity() = SettlementEntity(
    id = id, groupId = groupId, payerId = payerId, receiverId = receiverId,
    amountCents = amount.toCents(), method = method, createdAt = createdAt, updatedAt = updatedAt,
    isPending = isPending, closedAt = closedAt
)

// Several payers and the products of the ticket are kept as the JSON of the server
private val payerList = ListSerializer(PayerShareDto.serializer())
private val itemList = ListSerializer(ExpenseItemDto.serializer())

internal fun List<PayerShareDto>.payersToJson(): String? = ifEmpty { null }?.let { apiJson.encodeToString(payerList, it) }
internal fun List<ExpenseItemDto>.itemsToJson(): String? = ifEmpty { null }?.let { apiJson.encodeToString(itemList, it) }
internal fun String?.toPayerDtos(): List<PayerShareDto> = this?.let { apiJson.decodeFromString(payerList, it) }.orEmpty()
internal fun String?.toItemDtos(): List<ExpenseItemDto> = this?.let { apiJson.decodeFromString(itemList, it) }.orEmpty()

internal fun Payer.toDto() = PayerShareDto(memberId, amountCents.toAmount())
internal fun TicketItem.toDto() = ExpenseItemDto(name, amountCents.toAmount(), memberIds)

// Local -> domain

// The server names whoever deleted their account in English
private fun deletedAccountName() = if (deviceLanguageTag().lowercase().startsWith("es")) "Usuario eliminado" else "Deleted user"

internal fun GroupMemberEntity.toDomain() = GroupMember(
    id = id, groupId = groupId, userId = userId, name = if (accountDeleted) deletedAccountName() else name,
    accountDeleted = accountDeleted, leftAt = leftAt, avatarUrl = avatarUrl, weight = weight, reviewsPayments = reviewsPayments
)

internal fun GroupWithMembers.toDomain() = Group(
    id = group.id, name = group.name, currency = group.currency, icon = group.icon,
    createdById = group.createdById, createdAt = group.createdAt, updatedAt = group.updatedAt,
    // Whoever created it and then by name: the server does not give them in any order
    members = members.map { it.toDomain() }.sortedWith(compareByDescending<GroupMember> { it.userId == group.createdById }.thenBy { it.name.lowercase() }.thenBy { it.id }),
    syncState = group.syncState.toSyncState(), isArchived = group.isArchived
)

internal fun ExpenseSplitEntity.toDomain() = ExpenseSplit(
    id = id, expenseId = expenseId, owedById = owedById,
    amountCents = amountCents, percentage = percentage
)

internal fun ExpenseWithSplits.toDomain() = Expense(
    id = expense.id, groupId = expense.groupId, paidById = expense.paidById,
    description = expense.description, amountCents = expense.amountCents,
    category = expense.category, receiptUrl = expense.receiptUrl,
    createdAt = expense.createdAt, splits = splits.map { it.toDomain() },
    syncState = expense.syncState.toSyncState(), archivedAt = expense.archivedAt,
    payers = expense.payers.toPayerDtos().map { Payer(it.memberId, it.amount.toCents()) },
    items = expense.items.toItemDtos().map { TicketItem(it.name, it.amount.toCents(), it.memberIds) },
    closedAt = expense.closedAt
)

internal fun SettlementEntity.toDomain() = Settlement(
    id = id, groupId = groupId, payerId = payerId, receiverId = receiverId,
    amountCents = amountCents, method = method, createdAt = createdAt, syncState = syncState.toSyncState(),
    isPending = isPending, closedAt = closedAt
)

private fun Int.toSyncState() = when (this) {
    SyncStates.PENDING -> SyncState.PENDING
    SyncStates.FAILED -> SyncState.FAILED
    else -> SyncState.SYNCED
}

// Remote -> domain

internal fun UserDto.toDomain() = Profile(
    id = id, name = name, email = email, phone = phone, avatarUrl = avatarUrl,
    birthDate = birthDate, gender = Gender.entries.firstOrNull { it.name == gender }
)

internal fun InvitationDto.toDomain() = Invitation(code = code, expiresAt = expiresAt, maxUses = maxUses, uses = uses)

internal fun BalanceDto.toDomain() = GroupBalance(
    balances = balances.associate { it.memberId to it.amount.toCents() },
    transfers = transfers.map { Transfer(it.fromMemberId, it.toMemberId, it.amount.toCents()) }
)

internal fun ActivityLogDto.toDomain() = ActivityEntry(
    id = id, actorUserId = userId, actorName = actorName, entityType = entityType, entityId = entityId,
    action = action, detail = changesSummary, createdAt = createdAt,
    changes = changes.map { ActivityChange(it.field, it.before, it.after) },
    payment = payment?.let { ActivityPayment(it.payerId, it.receiverId, it.amount.toCents(), it.method) }
)

internal fun ClaimableMemberDto.toDomain() = ClaimableMember(id = id, name = name)

internal fun InvitationPreviewDto.toDomain() = InvitationPreview(
    groupId = groupId, groupName = groupName, icon = icon, memberCount = memberCount,
    claimableMembers = claimableMembers.map { it.toDomain() }
)
