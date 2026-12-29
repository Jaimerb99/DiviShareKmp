package com.jrb.divishare.presentation.screens.joingroup

import com.jrb.divishare.domain.model.INVITATION_CODE_LENGTH
import com.jrb.divishare.domain.model.InvitationPreview
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class JoinGroupUiState(
    val code: String = "",
    val isLoading: Boolean = false,
    // Set once the code has been checked: what it opens and who the user could be
    val preview: InvitationPreview? = null,
    // The former or ghost member the user says they are; null when they are new
    val claimMemberId: String? = null,
    // They want to confirm the payments that others say they have made to them
    val reviewsPayments: Boolean = false
) : BaseContract.UiState {
    val isCodeComplete: Boolean get() = code.length == INVITATION_CODE_LENGTH
}

sealed class JoinGroupUiIntent : BaseContract.UiIntent {
    data class CodeChanged(val code: String) : JoinGroupUiIntent()
    data object ClickCheckCode : JoinGroupUiIntent()
    data class SelectMember(val memberId: String?) : JoinGroupUiIntent()
    data class SetReviewsPayments(val reviews: Boolean) : JoinGroupUiIntent()
    data object ClickJoin : JoinGroupUiIntent()
    data object ClickBack : JoinGroupUiIntent()
    data object Reset : JoinGroupUiIntent()
}

sealed class JoinGroupUiEffect : BaseContract.UiEffect {
    data object NavigateBack : JoinGroupUiEffect()
    data class NavigateToHome(val groupId: String) : JoinGroupUiEffect()
    data class ShowError(val message: UiText) : JoinGroupUiEffect()
}
