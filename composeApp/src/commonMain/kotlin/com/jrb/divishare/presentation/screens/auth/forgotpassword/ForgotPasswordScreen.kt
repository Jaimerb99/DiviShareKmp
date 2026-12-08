package com.jrb.divishare.presentation.screens.auth.forgotpassword

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.common.asString
import com.jrb.divishare.presentation.component.AdaptiveLayout
import com.jrb.divishare.presentation.component.AdaptiveScreen
import com.jrb.divishare.presentation.component.BackToolbar
import com.jrb.divishare.presentation.component.EmailTextField
import com.jrb.divishare.presentation.component.FeedbackDialog
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.PasswordRequirements
import com.jrb.divishare.presentation.component.PasswordTextField
import com.jrb.divishare.presentation.component.PinTextField
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.WindowWidthClass
import com.jrb.divishare.presentation.component.clearFocusOnTap
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.Constants
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.change_password_instruction
import divishare.composeapp.generated.resources.change_password_title
import divishare.composeapp.generated.resources.confirm_password_label
import divishare.composeapp.generated.resources.enter_email_label
import divishare.composeapp.generated.resources.forgot_password_appbar
import divishare.composeapp.generated.resources.ic_empty_inbox
import divishare.composeapp.generated.resources.next_button
import divishare.composeapp.generated.resources.ok
import divishare.composeapp.generated.resources.password
import divishare.composeapp.generated.resources.password_reset_success_title
import divishare.composeapp.generated.resources.recovery_pin_label
import divishare.composeapp.generated.resources.reset_password_button
import divishare.composeapp.generated.resources.reset_password_instruction
import divishare.composeapp.generated.resources.reset_password_title
import divishare.composeapp.generated.resources.set_password_appbar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val PanelRadius = 32.dp
private val PanelPadding = 24.dp

@Composable
fun ForgotPasswordScreen(
    viewModel: ForgotPasswordViewModel = koinViewModel(),
    initialEmail: String = "",
    onBack: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        if (initialEmail.isNotBlank()) viewModel.sendIntent(ForgotPasswordUiIntent.EmailChanged(initialEmail))
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ForgotPasswordUiEffect.NavigateBack -> onBack()
                is ForgotPasswordUiEffect.NavigateToLogin -> onNavigateToLogin()
                // showFeedback suspends until dismissed, so it must not block the collector
                is ForgotPasswordUiEffect.ShowError -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR)
                }
                is ForgotPasswordUiEffect.ShowMessage -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.SUCCESS)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ForgotPasswordContent(state = state, onIntent = viewModel::sendIntent)
        FeedbackSnackbarHost(snackbarHostState)
    }

    state.resetSuccessMessage?.let { message ->
        FeedbackDialog(
            title = stringResource(Res.string.password_reset_success_title),
            message = message.asString(),
            confirmText = stringResource(Res.string.ok),
            onConfirm = { viewModel.sendIntent(ForgotPasswordUiIntent.DismissResetSuccess) }
        )
    }
}

@Composable
private fun ForgotPasswordContent(
    state: ForgotPasswordUiState,
    onIntent: (ForgotPasswordUiIntent) -> Unit
) {
    Crossfade(targetState = state.step) { step ->
        when (step) {
            ForgotPasswordStep.EMAIL -> EmailStep(state, onIntent)
            ForgotPasswordStep.RESET_PASSWORD -> ResetStep(state, onIntent)
        }
    }
}

@Composable
private fun StepHeader(title: String, instruction: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = instruction,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InboxImage(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.ic_empty_inbox),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
private fun EmailForm(state: ForgotPasswordUiState, onIntent: (ForgotPasswordUiIntent) -> Unit) {
    Labeled(
        label = stringResource(Res.string.enter_email_label),
        textColor = MaterialTheme.colorScheme.onPrimary
    ) {
        EmailTextField(
            value = state.email,
            onValueChange = { onIntent(ForgotPasswordUiIntent.EmailChanged(it)) },
            inverted = true
        )
    }

    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

    TextButtonBox(
        modifier = Modifier.width(180.dp),
        text = stringResource(Res.string.next_button),
        enabled = state.isEmailButtonEnabled && !state.isLoading,
        onClick = { onIntent(ForgotPasswordUiIntent.SubmitEmail) }
    )
}

@Composable
private fun EmailPanel(
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(PanelPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun EmailStep(state: ForgotPasswordUiState, onIntent: (ForgotPasswordUiIntent) -> Unit) {
    val title = stringResource(Res.string.reset_password_title)
    val instruction = stringResource(Res.string.reset_password_instruction)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .clearFocusOnTap()
        ) {
            BackToolbar(
                title = stringResource(Res.string.forgot_password_appbar),
                onBack = { onIntent(ForgotPasswordUiIntent.ClickBack) }
            )

            AdaptiveLayout(Modifier.weight(1f).fillMaxWidth()) { widthClass ->
                if (widthClass == WindowWidthClass.Expanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                            .padding(DiviShareDimens.SpacingExtraLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraLarge)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StepHeader(title, instruction)
                            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingExtraLarge))
                            InboxImage(Modifier.fillMaxWidth(0.8f))
                        }
                        EmailPanel(
                            shape = RoundedCornerShape(PanelRadius),
                            modifier = Modifier.weight(1f)
                        ) {
                            EmailForm(state, onIntent)
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = DiviShareDimens.ScreenPadding)
                                .padding(top = DiviShareDimens.SpacingMedium)
                        ) {
                            StepHeader(title, instruction)
                        }
                        EmailPanel(
                            shape = RoundedCornerShape(topStart = PanelRadius, topEnd = PanelRadius),
                            modifier = Modifier.fillMaxWidth().weight(2.5f)
                        ) {
                            EmailForm(state, onIntent)
                            Spacer(modifier = Modifier.weight(1f))
                            InboxImage(Modifier.fillMaxWidth().widthIn(max = 320.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetStep(state: ForgotPasswordUiState, onIntent: (ForgotPasswordUiIntent) -> Unit) {
    AdaptiveScreen(
        topBar = {
            BackToolbar(
                title = stringResource(Res.string.set_password_appbar),
                onBack = { onIntent(ForgotPasswordUiIntent.ClickBack) }
            )
        },
        hero = {
            StepHeader(
                title = stringResource(Res.string.change_password_title),
                instruction = stringResource(Res.string.change_password_instruction, Constants.OTP_LENGTH)
            )
        }
    ) {
        Labeled(label = stringResource(Res.string.recovery_pin_label)) {
            PinTextField(
                value = state.pin,
                onValueChange = { onIntent(ForgotPasswordUiIntent.PinChanged(it)) },
                shakeTrigger = state.pinErrorCount
            )
        }
        if (state.isPinVerified) {
            Labeled(label = stringResource(Res.string.password)) {
                PasswordTextField(
                    value = state.newPassword,
                    onValueChange = { onIntent(ForgotPasswordUiIntent.PasswordChanged(it)) }
                )
            }
            PasswordRequirements(password = state.newPassword, showErrors = state.showPasswordErrors)
            Labeled(label = stringResource(Res.string.confirm_password_label)) {
                PasswordTextField(
                    value = state.confirmPassword,
                    onValueChange = { onIntent(ForgotPasswordUiIntent.ConfirmPasswordChanged(it)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        TextButtonBox(
            modifier = Modifier.width(200.dp),
            text = stringResource(Res.string.reset_password_button),
            enabled = state.isPinVerified && !state.isLoading,
            onClick = { onIntent(ForgotPasswordUiIntent.SubmitReset) }
        )
    }
}

@Composable
private fun ForgotPasswordPreviewContent(step: ForgotPasswordStep, darkTheme: Boolean = false) {
    DiviShareTheme(darkTheme = darkTheme) {
        ForgotPasswordContent(state = ForgotPasswordUiState(step = step), onIntent = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Email - Compact")
@Composable
private fun EmailCompactPreview() = ForgotPasswordPreviewContent(ForgotPasswordStep.EMAIL)

@Preview(showBackground = true, widthDp = 900, heightDp = 600, name = "Email - Expanded")
@Composable
private fun EmailExpandedPreview() = ForgotPasswordPreviewContent(ForgotPasswordStep.EMAIL)

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Email - Compact dark")
@Composable
private fun EmailDarkPreview() = ForgotPasswordPreviewContent(ForgotPasswordStep.EMAIL, darkTheme = true)

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Reset - Compact")
@Composable
private fun ResetCompactPreview() = ForgotPasswordPreviewContent(ForgotPasswordStep.RESET_PASSWORD)

@Preview(showBackground = true, widthDp = 900, heightDp = 600, name = "Reset - Expanded")
@Composable
private fun ResetExpandedPreview() = ForgotPasswordPreviewContent(ForgotPasswordStep.RESET_PASSWORD)