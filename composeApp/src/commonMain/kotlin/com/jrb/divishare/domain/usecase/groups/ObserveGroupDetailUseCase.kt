package com.jrb.divishare.domain.usecase.groups

import com.jrb.divishare.domain.model.GroupDetail
import com.jrb.divishare.domain.model.computeBalances
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull

class ObserveGroupDetailUseCase(
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository,
    private val settlementRepository: SettlementRepository
) {
    operator fun invoke(groupId: String): Flow<GroupDetail> = combine(
        groupRepository.observeGroup(groupId).filterNotNull(),
        expenseRepository.observeExpenses(groupId),
        settlementRepository.observeSettlements(groupId)
    ) { group, expenses, settlements ->
        GroupDetail(
            group = group,
            expenses = expenses,
            settlements = settlements,
            balances = computeBalances(group.members, expenses, settlements)
        )
    }
}