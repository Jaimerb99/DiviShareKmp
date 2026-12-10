package com.jrb.divishare.presentation.screens.onboarding

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.usecase.auth.CompleteOnboardingUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.illustration_finances
import divishare.composeapp.generated.resources.illustration_globe
import divishare.composeapp.generated.resources.illustration_puzzle
import divishare.composeapp.generated.resources.illustration_security
import divishare.composeapp.generated.resources.illustration_windows
import divishare.composeapp.generated.resources.onboarding_desc_1
import divishare.composeapp.generated.resources.onboarding_desc_2
import divishare.composeapp.generated.resources.onboarding_desc_3
import divishare.composeapp.generated.resources.onboarding_desc_4
import divishare.composeapp.generated.resources.onboarding_desc_5
import divishare.composeapp.generated.resources.onboarding_title_1
import divishare.composeapp.generated.resources.onboarding_title_2
import divishare.composeapp.generated.resources.onboarding_title_3
import divishare.composeapp.generated.resources.onboarding_title_4
import divishare.composeapp.generated.resources.onboarding_title_5
import kotlinx.coroutines.launch

internal val OnboardingPages = listOf(
    OnboardingPage(Res.string.onboarding_title_1, Res.string.onboarding_desc_1, Res.drawable.illustration_finances),
    OnboardingPage(Res.string.onboarding_title_2, Res.string.onboarding_desc_2, Res.drawable.illustration_windows),
    OnboardingPage(Res.string.onboarding_title_3, Res.string.onboarding_desc_3, Res.drawable.illustration_puzzle),
    OnboardingPage(Res.string.onboarding_title_4, Res.string.onboarding_desc_4, Res.drawable.illustration_globe),
    OnboardingPage(Res.string.onboarding_title_5, Res.string.onboarding_desc_5, Res.drawable.illustration_security)
)

class OnboardingViewModel(
    private val completeOnboardingUseCase: CompleteOnboardingUseCase
) : BaseViewModel<OnboardingUiState, OnboardingUiIntent, OnboardingUiEffect>() {

    override val initialState = OnboardingUiState()

    override fun reduce(intent: OnboardingUiIntent) {
        when (intent) {
            is OnboardingUiIntent.LoadPages -> updateState { copy(pages = OnboardingPages) }
            is OnboardingUiIntent.ClickNext -> handleNext()
            is OnboardingUiIntent.ClickSkip -> finishOnboarding()
            is OnboardingUiIntent.PageChanged -> updateState { copy(currentPage = intent.page) }
        }
    }

    private fun handleNext() {
        val isLastPage = currentState.currentPage >= currentState.pages.size - 1

        if (isLastPage) {
            finishOnboarding()
        } else {
            updateState { copy(currentPage = currentPage + 1) }
        }
    }

    private fun finishOnboarding() {
        viewModelScope.launch {
            completeOnboardingUseCase()
            sendEffect(OnboardingUiEffect.NavigateToLogin)
        }
    }
}