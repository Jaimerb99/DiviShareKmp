package com.jrb.divishare.presentation.screens.activity

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ActivityRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.SettlementRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class ActivityViewModel(
    private val activityRepository: ActivityRepository,
    private val groupRepository: GroupRepository,
    private val settlementRepository: SettlementRepository
) : BaseViewModel<ActivityUiState, ActivityUiIntent, ActivityUiEffect>() {

    override val initialState = ActivityUiState()

    private var loadedPages = 0

    override fun reduce(intent: ActivityUiIntent) {
        when (intent) {
            is ActivityUiIntent.LoadActivity -> {
                if (intent.groupId.isBlank() || intent.groupId == currentState.groupId) return
                updateState { copy(groupId = intent.groupId, isLoading = true) }
                groupRepository.observeGroup(intent.groupId)
                    .onEach { group -> updateState { copy(creatorId = group?.createdById.orEmpty(), currency = group?.currency.orEmpty(), members = group?.members.orEmpty()) } }
                    .launchIn(viewModelScope)
                settlementRepository.observeSettlements(intent.groupId)
                    .onEach { settlements -> updateState { copy(settlements = settlements.associateBy { it.id }) } }
                    .launchIn(viewModelScope)
                loadPage(page = 1)
            }
            is ActivityUiIntent.LoadMore -> if (currentState.hasMore) loadPage(page = loadedPages + 1)
        }
    }

    private fun loadPage(page: Int) {
        if (currentState.isLoadingMore) return
        updateState { copy(isLoadingMore = true) }

        viewModelScope.launch {
            when (val result = activityRepository.getActivity(currentState.groupId, page)) {
                is DiviResult.Success -> {
                    loadedPages = page
                    updateState {
                        copy(
                            entries = if (page == 1) result.data.entries else entries + result.data.entries,
                            hasMore = result.data.hasMore,
                            isLoading = false,
                            isLoadingMore = false
                        )
                    }
                }
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false, isLoadingMore = false) }
                    sendEffect(ActivityUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }
}
