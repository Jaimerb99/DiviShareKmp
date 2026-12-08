package com.jrb.divishare.presentation.screens.joingroup

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.INVITATION_CODE_LENGTH
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.launch

class JoinGroupViewModel(
    private val groupRepository: GroupRepository
) : BaseViewModel<JoinGroupUiState, JoinGroupUiIntent, JoinGroupUiEffect>() {

    override val initialState = JoinGroupUiState()

    override fun reduce(intent: JoinGroupUiIntent) {
        when (intent) {
            is JoinGroupUiIntent.CodeChanged -> updateState {
                copy(code = intent.code.filter { it.isLetterOrDigit() }.uppercase().take(INVITATION_CODE_LENGTH))
            }
            is JoinGroupUiIntent.ClickCheckCode -> checkCode()
            is JoinGroupUiIntent.SelectMember -> updateState { copy(claimMemberId = intent.memberId) }
            is JoinGroupUiIntent.ClickJoin -> join()
            is JoinGroupUiIntent.Reset -> updateState { JoinGroupUiState() }
            is JoinGroupUiIntent.ClickBack ->
                if (currentState.preview != null) updateState { copy(preview = null, claimMemberId = null) }
                else sendEffect(JoinGroupUiEffect.NavigateBack)
        }
    }

    private fun checkCode() {
        val state = currentState
        if (!state.isCodeComplete || state.isLoading) return

        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            val result = groupRepository.previewInvitation(state.code)
            updateState { copy(isLoading = false) }

            when (result) {
                is DiviResult.Success -> updateState { copy(preview = result.data, claimMemberId = null) }
                is DiviResult.Error -> sendEffect(JoinGroupUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun join() {
        val state = currentState
        if (state.preview == null || state.isLoading) return

        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            val result = groupRepository.joinGroup(state.code, state.claimMemberId)
            updateState { copy(isLoading = false) }

            when (result) {
                is DiviResult.Success -> sendEffect(JoinGroupUiEffect.NavigateToHome(result.data))
                is DiviResult.Error -> sendEffect(JoinGroupUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }
}
