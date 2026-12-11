package com.jrb.divishare.presentation.screens.auth.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.component.AdaptiveScreen
import com.jrb.divishare.presentation.component.EmailTextField
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.LoginToolbar
import com.jrb.divishare.presentation.component.PasswordTextField
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.rememberIllustrationPainter
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.dont_have_account
import divishare.composeapp.generated.resources.email
import divishare.composeapp.generated.resources.forgot_password
import divishare.composeapp.generated.resources.log_in
import divishare.composeapp.generated.resources.login_image_desc
import divishare.composeapp.generated.resources.illustration_login
import divishare.composeapp.generated.resources.password
import divishare.composeapp.generated.resources.sign_up
import divishare.composeapp.generated.resources.welcome_aboard
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(
    viewModel: LoginViewModel = koinViewModel(),
    onNavigateToOnboarding: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToForgotPassword: (email: String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.sendIntent(LoginUiIntent.CheckOnboardingStatus)
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is LoginUiEffect.NavigateToOnboarding -> onNavigateToOnboarding()
                is LoginUiEffect.NavigateToHome -> onNavigateToHome()
                is LoginUiEffect.NavigateToForgotPassword -> onNavigateToForgotPassword(effect.email)
                is LoginUiEffect.NavigateToRegister -> onNavigateToRegister()
                // showFeedback suspends until dismissed, so it must not block the collector
                is LoginUiEffect.ShowError -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!state.isCheckingOnboarding) {
            LoginContent(state = state, onIntent = viewModel::sendIntent)
        }
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@Composable
fun LoginContent(
    state: LoginUiState,
    onIntent: (LoginUiIntent) -> Unit
) {
    val signUpPrompt = stringResource(Res.string.dont_have_account)
    val signUpAction = stringResource(Res.string.sign_up)

    AdaptiveScreen(
        topBar = { LoginToolbar() },
        hero = {
            Text(
                text = stringResource(Res.string.welcome_aboard),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
            Image(
                painter = rememberIllustrationPainter(Res.drawable.illustration_login),
                contentDescription = stringResource(Res.string.login_image_desc),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = DiviShareDimens.FormMaxWidth)
                    .fillMaxWidth()
            )
        }
    ) {
        Labeled(label = stringResource(Res.string.email)) {
            EmailTextField(value = state.email, onValueChange = { onIntent(LoginUiIntent.EmailChanged(it)) })
        }
        Labeled(label = stringResource(Res.string.password)) {
            PasswordTextField(value = state.password, onValueChange = { onIntent(LoginUiIntent.PasswordChanged(it)) })
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        TextButtonBox(
            modifier = Modifier.widthIn(min = 180.dp),
            text = stringResource(Res.string.log_in),
            enabled = state.isLoginButtonEnabled,
            onClick = { onIntent(LoginUiIntent.SubmitLogin) }
        )

        TextButton(
            onClick = { onIntent(LoginUiIntent.ClickForgotPassword) },
            colors = ButtonDefaults.textButtonColors(contentColor = DiviShareTheme.colors.info)
        ) {
            Text(
                text = stringResource(Res.string.forgot_password),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        TextButton(
            onClick = { onIntent(LoginUiIntent.ClickSignUp) },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onBackground)
        ) {
            Text(
                text = buildAnnotatedString {
                    append(signUpPrompt)
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(signUpAction) }
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoginPreviewContent(darkTheme: Boolean = false) {
    DiviShareTheme(darkTheme = darkTheme) {
        LoginContent(state = LoginUiState(), onIntent = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Compact")
@Composable
private fun LoginCompactPreview() = LoginPreviewContent()

@Preview(showBackground = true, widthDp = 700, heightDp = 900, name = "Medium")
@Composable
private fun LoginMediumPreview() = LoginPreviewContent()

@Preview(showBackground = true, widthDp = 900, heightDp = 520, name = "Expanded")
@Composable
private fun LoginExpandedPreview() = LoginPreviewContent()

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Compact dark")
@Composable
private fun LoginDarkPreview() = LoginPreviewContent(darkTheme = true)