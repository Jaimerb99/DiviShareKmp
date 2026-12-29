package com.jrb.divishare.presentation.screens.home

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.lastMovements
import com.jrb.divishare.domain.model.ownBalances
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.NoticeRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.domain.repo.SettlementRepository
import com.jrb.divishare.domain.repo.SyncRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class HomeViewModel(
    private val groupRepository: GroupRepository,
    private val userRepository: UserRepository,
    private val syncRepository: SyncRepository,
    expenseRepository: ExpenseRepository,
    settlementRepository: SettlementRepository,
    settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository,
    notices: NoticeRepository
) : BaseViewModel<HomeUiState, HomeUiIntent, HomeUiEffect>() {

    override val initialState = HomeUiState()

    init {
        // The screen shows what is cached right away; LoadGroups only brings it up to date. An empty cache is not
        // "no groups" until the server has answered
        groupRepository.observeGroups()
            .onEach { groups -> updateState { copy(groups = groups, isLoading = isLoading && groups.isEmpty()) } }
            .launchIn(viewModelScope)

        userRepository.observeProfile()
            .onEach { profile -> updateState { copy(profile = profile) } }
            .launchIn(viewModelScope)

        combine(
            userRepository.observeProfile().filterNotNull().map { it.id }.distinctUntilChanged(),
            groupRepository.observeGroups(),
            expenseRepository.observeAllExpenses(),
            settlementRepository.observeAllSettlements()
        ) { userId, groups, expenses, settlements ->
            ownBalances(userId, groups, expenses, settlements) to lastMovements(groups, expenses, settlements)
        }
            .flowOn(Dispatchers.Default)
            .onEach { (balances, movements) -> updateState { copy(balances = balances, movements = movements) } }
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
        viewModelScope.launch { notices.keep() }
    }

    override fun reduce(intent: HomeUiIntent) {
        when (intent) {
            is HomeUiIntent.LoadGroups -> refresh()
            is HomeUiIntent.ClickGroup -> sendEffect(HomeUiEffect.NavigateToProject(intent.groupId))
            is HomeUiIntent.ToggleArchived -> updateState { copy(showArchived = !showArchived) }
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
                // Only when the session is really over; a server that is restarting is not a reason to throw them out
                if (groups.error == DiviError.Unauthorized && !userRepository.observeIsSignedIn().first()) {
                    userRepository.logout()
                    sendEffect(HomeUiEffect.NavigateToLogin)
                } else if (groups.error != DiviError.NetworkError || currentState.groups.isEmpty()) {
                    // Without a connection the groups kept on the device are already on screen, and an icon says it
                    sendEffect(HomeUiEffect.ShowError(groups.error.toUiText()))
                }
            }
        }
    }
}
