package com.jrb.divishare.presentation.screens.activity

import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class ActivityUiState(
    val groupId: String = "",
    // Who created the group: their lines in the log carry a crown
    val creatorId: String = "",
    val currency: String = "",
    // What a payment line needs to say who paid whom
    val members: List<GroupMember> = emptyList(),
    val settlements: Map<String, Settlement> = emptyMap(),
    val entries: List<ActivityEntry> = emptyList(),
    val hasMore: Boolean = false,
    // True until the first answer, so an empty list is not shown while it is still loading
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false
) : BaseContract.UiState

sealed class ActivityUiIntent : BaseContract.UiIntent {
    data class LoadActivity(val groupId: String) : ActivityUiIntent()
    data object LoadMore : ActivityUiIntent()
}

sealed class ActivityUiEffect : BaseContract.UiEffect {
    data class ShowError(val message: UiText) : ActivityUiEffect()
}
