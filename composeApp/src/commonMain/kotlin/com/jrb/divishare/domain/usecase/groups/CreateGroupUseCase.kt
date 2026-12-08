package com.jrb.divishare.domain.usecase.groups

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.repo.GroupRepository

class CreateGroupUseCase(
    private val groupRepository: GroupRepository
) {
    /** The backend adds the creator as the first member, so only the other participants are sent. */
    suspend operator fun invoke(
        name: String,
        currency: String,
        icon: String,
        otherMembers: List<NewMember>
    ): DiviResult<String> = groupRepository.createGroup(
        name = name,
        currency = currency,
        icon = icon,
        members = otherMembers
    )
}
