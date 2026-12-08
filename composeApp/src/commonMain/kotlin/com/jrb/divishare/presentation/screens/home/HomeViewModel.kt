package com.jrb.divishare.presentation.screens.home

import com.jrb.divishare.domain.repo.SettingsRepository
import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.SyncRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class HomeViewModel(
    private val groupRepository: GroupRepository,
    private val userRepository: UserRepository,
    private val syncRepository: SyncRepository,
    settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository
) : BaseViewModel<HomeUiState, HomeUiIntent, HomeUiEffect>() {

    override val initialState = HomeUiState()

    init {
        // The screen shows what is cached right away; LoadGroups only brings it up to date
        groupRepository.observeGroups()
            .onEach { groups -> updateState { copy(groups = groups, isLoading = false) } }
            .launchIn(viewModelScope)

        userRepository.observeProfile()
            .onEach { profile -> updateState { copy(profile = profile) } }
            .launchIn(viewModelScope)

        userRepository.observeOwnAvatar()
            .onEach { avatar -> updateState { copy(ownAvatar = avatar) } }
            .launchIn(viewModelScope)

        syncRepository.observeStatus()
            .onEach { status -> updateState { copy(syncStatus = status) } }
            .launchIn(viewModelScope)

        settingsRepository.observeSettings()
            .onEach { settings -> updateState { copy(showSyncIndicator = settings.showSyncIndicator) } }
            .launchIn(viewModelScope)

        // Keeps the rates behind the approximate amounts fresh; a failure just leaves the last ones
        viewModelScope.launch { currencyRepository.refreshRates() }
    }

    override fun reduce(intent: HomeUiIntent) {
        when (intent) {
            is HomeUiIntent.LoadGroups -> refresh()
            is HomeUiIntent.ClickGroup -> sendEffect(HomeUiEffect.NavigateToProject(intent.groupId))
            is HomeUiIntent.ClickAddProject -> sendEffect(HomeUiEffect.NavigateToNewProject)
            is HomeUiIntent.ClickProfile -> sendEffect(HomeUiEffect.NavigateToProfile)
            is HomeUiIntent.ChangeTab -> updateState { copy(currentTab = intent.tab) }
            is HomeUiIntent.RetrySync -> viewModelScope.launch { syncRepository.retryFailed() }
            is HomeUiIntent.DiscardFailedSync -> viewModelScope.launch { syncRepository.discardFailed() }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            val groups = groupRepository.refreshGroups()
            // Fetched in the same pass so the toolbar avatar follows renames made from another device
            userRepository.getMyProfile()
            updateState { copy(isLoading = false) }

            if (groups is DiviResult.Error) {
                if (groups.error == DiviError.Unauthorized) {
                    userRepository.logout()
                    sendEffect(HomeUiEffect.NavigateToLogin)
                } else {
                    sendEffect(HomeUiEffect.ShowError(groups.error.toUiText()))
                }
            }
        }
    }
}
