package com.jrb.divishare.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

abstract class BaseViewModel<
        UiState : BaseContract.UiState,
        UiIntent : BaseContract.UiIntent,
        UiEffect : BaseContract.UiEffect
        > : ViewModel() {

    protected abstract val initialState: UiState

    // Lazy because subclasses initialize `initialState` after this constructor has run
    private val _stateStateFlow: MutableStateFlow<UiState> by lazy { MutableStateFlow(initialState) }
    val stateStateFlow: StateFlow<UiState> get() = _stateStateFlow

    protected val currentState: UiState get() = _stateStateFlow.value

    private val intentsChannel = Channel<UiIntent>(Channel.UNLIMITED)
    private val effectsChannel = Channel<UiEffect>(Channel.BUFFERED)

    val effectFlow: Flow<UiEffect> = effectsChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            for (intent in intentsChannel) reduce(intent)
        }
    }

    fun sendIntent(intent: UiIntent) {
        intentsChannel.trySend(intent)
    }

    protected fun updateState(reducer: UiState.() -> UiState) {
        _stateStateFlow.update(reducer)
    }

    // One-shot events for the UI (navigation, snackbars)
    protected fun sendEffect(effect: UiEffect) {
        effectsChannel.trySend(effect)
    }

    protected abstract fun reduce(intent: UiIntent)
}