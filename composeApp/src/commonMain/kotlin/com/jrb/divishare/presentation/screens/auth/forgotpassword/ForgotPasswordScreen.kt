package com.jrb.divishare.presentation.screens.auth.forgotpassword

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.component.EmailTextField
import com.jrb.divishare.presentation.component.FeedbackDialog
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.PasswordTextField
import com.jrb.divishare.presentation.component.PinTextField
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.component.BackToolbar
import com.jrb.divishare.presentation.common.asString
import com.jrb.divishare.utils.Constants
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import divishare.composeapp.generated.resources.*

import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ForgotPasswordScreen(
    viewModel: ForgotPasswordViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ForgotPasswordUiEffect.NavigateBack -> onBack()
                is ForgotPasswordUiEffect.NavigateToLogin -> onNavigateToLogin()
                is ForgotPasswordUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
                is ForgotPasswordUiEffect.ShowMessage -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.SUCCESS) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ForgotPasswordContent(state = state, onIntent = { viewModel.sendIntent(it) })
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
private fun ForgotPasswordContent(state: ForgotPasswordUiState, onIntent: (ForgotPasswordUiIntent) -> Unit) {
    val focusManager = LocalFocusManager.current

    val titleKey = if (state.step == ForgotPasswordStep.EMAIL) {
        stringResource(Res.string.forgot_password_appbar)
    } else {
        stringResource(Res.string.set_password_appbar)
    }

    Scaffold(
        modifier = Modifier.background(color = MaterialTheme.colorScheme.background).pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) },
        topBar = { Box(modifier = Modifier.padding(top = 10.dp)) { BackToolbar(title = titleKey, onBack = { onIntent(ForgotPasswordUiIntent.ClickBack) }) } }
    ) { padding ->
        Crossfade(
            targetState = state.step, label = "StepTransition",
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()).imePadding()
        ) { step ->
            when (step) {
                ForgotPasswordStep.EMAIL -> EmailStepContent(state, onIntent)
                ForgotPasswordStep.RESET_PASSWORD -> ResetStepContent(state, onIntent)
            }
        }
    }
}

@Composable
private fun EmailStepContent(state: ForgotPasswordUiState, onIntent: (ForgotPasswordUiIntent) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= 800.dp) {
            // Desktop design
            Row(modifier = Modifier.fillMaxSize().padding(32.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 32.dp)) {
                    Text(stringResource(Res.string.reset_password_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(stringResource(Res.string.reset_password_instruction), style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(40.dp))
                    Image(painter = painterResource(resource = Res.drawable.ic_empty_inbox), contentDescription = null, modifier = Modifier.fillMaxWidth(0.8f), contentScale = ContentScale.Fit)
                }
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)).padding(32.dp)
                ) {
                    Labeled(label = stringResource(Res.string.enter_email_label), textColor = Color.White) { EmailTextField(value = state.email, onValueChange = { onIntent(ForgotPasswordUiIntent.EmailChanged(it)) }, inverted = true) }
                    Spacer(modifier = Modifier.height(32.dp))
                    TextButtonBox(modifier = Modifier.align(Alignment.CenterHorizontally).width(180.dp).height(48.dp), text = stringResource(Res.string.next_button), enabled = state.isEmailButtonEnabled && !state.isLoading, onClick = { onIntent(ForgotPasswordUiIntent.SubmitEmail) })
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 16.dp).weight(1f)) {
                    Text(stringResource(Res.string.reset_password_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(stringResource(Res.string.reset_password_instruction), style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                }
                Column(Modifier.fillMaxWidth().weight(2.5f).clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)).padding(24.dp)) {
                    Labeled(label = stringResource(Res.string.enter_email_label), textColor = Color.White) { EmailTextField(state.email, { onIntent(ForgotPasswordUiIntent.EmailChanged(it)) }, inverted = true) }
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButtonBox(modifier = Modifier.align(Alignment.CenterHorizontally).width(180.dp).height(48.dp), text = stringResource(Res.string.next_button), enabled = state.isEmailButtonEnabled && !state.isLoading, onClick = { onIntent(ForgotPasswordUiIntent.SubmitEmail) })
                    Spacer(modifier = Modifier.weight(1f))
                    Image(painter = painterResource(resource = Res.drawable.ic_empty_inbox), contentDescription = null, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                }
            }
        }
    }
}

@Composable
private fun ResetStepContent(state: ForgotPasswordUiState, onIntent: (ForgotPasswordUiIntent) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= 800.dp) {
            Row(modifier = Modifier.fillMaxSize().padding(32.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 32.dp)) {
                    Text(stringResource(Res.string.change_password_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(Res.string.change_password_instruction, Constants.OTP_LENGTH),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Labeled(stringResource(Res.string.recovery_pin_label)) { PinTextField(state.pin, { onIntent(ForgotPasswordUiIntent.PinChanged(it)) }, false, Constants.OTP_LENGTH) }
                    Labeled(stringResource(Res.string.password)) { PasswordTextField(state.newPassword, { onIntent(ForgotPasswordUiIntent.PasswordChanged(it)) }, false) }
                    Labeled(stringResource(Res.string.confirm_password_label)) { PasswordTextField(state.confirmPassword, { onIntent(ForgotPasswordUiIntent.ConfirmPasswordChanged(it)) }, false) }
                    Spacer(modifier = Modifier.height(32.dp))
                    TextButtonBox(modifier = Modifier.align(Alignment.CenterHorizontally).width(200.dp).height(48.dp), text = stringResource(Res.string.reset_password_button), enabled = state.isResetButtonEnabled && !state.isLoading, onClick = { onIntent(ForgotPasswordUiIntent.SubmitReset) })
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 16.dp)) {
                Text(stringResource(Res.string.change_password_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(12.dp))
                Text(stringResource(Res.string.change_password_instruction, Constants.OTP_LENGTH), style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(32.dp))
                Labeled(stringResource(Res.string.recovery_pin_label)) { PinTextField(state.pin, { onIntent(ForgotPasswordUiIntent.PinChanged(it)) }, false, Constants.OTP_LENGTH) }
                Labeled(stringResource(Res.string.password)) { PasswordTextField(state.newPassword, { onIntent(ForgotPasswordUiIntent.PasswordChanged(it)) }, false) }
                Labeled(stringResource(Res.string.confirm_password_label)) { PasswordTextField(state.confirmPassword, { onIntent(ForgotPasswordUiIntent.ConfirmPasswordChanged(it)) }, false) }
                Spacer(modifier = Modifier.height(32.dp))
                TextButtonBox(modifier = Modifier.align(Alignment.CenterHorizontally).width(200.dp).height(48.dp), text = stringResource(Res.string.reset_password_button), enabled = state.isResetButtonEnabled && !state.isLoading, onClick = { onIntent(ForgotPasswordUiIntent.SubmitReset) })
            }
        }
    }
}

@Preview(name = "Step 1: Email - Landscape", widthDp = 800, heightDp = 400)
@Composable
private fun PreviewStep1Landscape() {
    DiviShareTheme { ForgotPasswordContent(state = ForgotPasswordUiState(step = ForgotPasswordStep.EMAIL, email = ""), onIntent = {}) }
}

@Preview(name = "Step 2: Reset - Landscape", widthDp = 800, heightDp = 400)
@Composable
private fun PreviewStep2Landscape() {
    DiviShareTheme { ForgotPasswordContent(state = ForgotPasswordUiState(step = ForgotPasswordStep.RESET_PASSWORD, pin = ""), onIntent = {}) }
}

@Preview(name = "Step 1: Email")
@Composable
private fun PreviewStep1() {
    DiviShareTheme {
        ForgotPasswordContent(
            state = ForgotPasswordUiState(step = ForgotPasswordStep.EMAIL, email = ""),
            onIntent = {}
        )
    }
}

@Preview(name = "Step 2: Reset")
@Composable
private fun PreviewStep2() {
    DiviShareTheme {
        ForgotPasswordContent(
            state = ForgotPasswordUiState(step = ForgotPasswordStep.RESET_PASSWORD, pin = ""),
            onIntent = {}
        )
    }
}
