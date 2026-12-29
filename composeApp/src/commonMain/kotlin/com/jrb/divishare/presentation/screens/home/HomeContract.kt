package com.jrb.divishare.presentation.screens.home

import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.SyncStatus
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.navigation.Route

data class HomeUiState(
    val currentTab: Route = Route.Home,
    val groups: List<Group> = emptyList(),
    // What the person is owed (positive) or owes (negative) in each group, in cents
    val balances: Map<String, Long> = emptyMap(),
    // When something last happened in each group
    val movements: Map<String, Long> = emptyMap(),
    val showArchived: Boolean = false,
    val profile: Profile? = null,
    // Local copy of the own picture; shown before anything is downloaded
    val ownAvatar: ByteArray? = null,
    // True until the first answer (cache or server), so an empty cache shows a skeleton instead of the empty state
    val isLoading: Boolean = true,
    val syncStatus: SyncStatus = SyncStatus(),
    val showSyncIndicator: Boolean = true
) : BaseContract.UiState {
    /** Where something has happened lately goes first. */
    private val byMovement: List<Group> get() = groups.sortedByDescending { movements[it.id] ?: it.createdAt }
    val activeGroups: List<Group> get() = byMovement.filter { !it.isArchived }
    val archivedGroups: List<Group> get() = byMovement.filter { it.isArchived }
}

sealed class HomeUiIntent : BaseContract.UiIntent {
    data object LoadGroups : HomeUiIntent()
    data class ClickGroup(val groupId: String) : HomeUiIntent()
    data object ToggleArchived : HomeUiIntent()
    data object ClickAddProject : HomeUiIntent()
    data object ClickProfile : HomeUiIntent()
    data class ChangeTab(val tab: Route) : HomeUiIntent()
    data object RetrySync : HomeUiIntent()
    data object DiscardFailedSync : HomeUiIntent()
}

sealed class HomeUiEffect : BaseContract.UiEffect {
    data class NavigateToProject(val groupId: String) : HomeUiEffect()
    data object NavigateToNewProject : HomeUiEffect()
    data object NavigateToProfile : HomeUiEffect()
    data object NavigateToLogin : HomeUiEffect()
    data class ShowError(val message: UiText) : HomeUiEffect()
}
