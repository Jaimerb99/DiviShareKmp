package com.jrb.divishare.presentation.screens.joingroup

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.INVITATION_CODE_LENGTH
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.platform.AppLink
import com.jrb.divishare.platform.linkOf
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class JoinGroupViewModel(
    private val groupRepository: GroupRepository,
    private val userRepository: UserRepository
) : BaseViewModel<JoinGroupUiState, JoinGroupUiIntent, JoinGroupUiEffect>() {

    override val initialState = JoinGroupUiState()

    override fun reduce(intent: JoinGroupUiIntent) {
        when (intent) {
            is JoinGroupUiIntent.CodeChanged -> updateState {
                // Whoever pastes the whole link gets the same as with the code
                val pasted = (linkOf(intent.code) as? AppLink.Join)?.code ?: intent.code
                copy(code = pasted.filter { it.isLetterOrDigit() }.uppercase().take(INVITATION_CODE_LENGTH))
            }
            is JoinGroupUiIntent.ClickCheckCode -> checkCode()
            is JoinGroupUiIntent.SelectMember -> updateState { copy(claimMemberId = intent.memberId) }
            is JoinGroupUiIntent.SetReviewsPayments -> updateState { copy(reviewsPayments = intent.reviews) }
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
                is DiviResult.Success -> {
                    // Most of the times somebody had already added them by their name
                    val name = userRepository.observeProfile().first()?.name?.trim().orEmpty()
                    val firstName = name.substringBefore(' ')
                    val members = result.data.claimableMembers
                    val me = members.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: members.singleOrNull { it.name.equals(firstName, ignoreCase = true) }
                    updateState { copy(preview = result.data, claimMemberId = me?.id) }
                }
                is DiviResult.Error -> sendEffect(JoinGroupUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun join() {
        val state = currentState
        if (state.preview == null || state.isLoading) return

        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            val result = groupRepository.joinGroup(state.code, state.claimMemberId, state.reviewsPayments)
            updateState { copy(isLoading = false) }

            when (result) {
                is DiviResult.Success -> sendEffect(JoinGroupUiEffect.NavigateToHome(result.data))
                is DiviResult.Error -> sendEffect(JoinGroupUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }
}
