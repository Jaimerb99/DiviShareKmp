package com.jrb.divishare.presentation.screens.auth.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.platform.BrowserBackCloses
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
import com.jrb.divishare.presentation.component.windowSize
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.dont_have_account
import divishare.composeapp.generated.resources.email
import divishare.composeapp.generated.resources.forgot_password
import divishare.composeapp.generated.resources.google_continue
import divishare.composeapp.generated.resources.google_join
import divishare.composeapp.generated.resources.google_join_text
import divishare.composeapp.generated.resources.google_join_title
import divishare.composeapp.generated.resources.google_logo
import divishare.composeapp.generated.resources.google_waiting
import divishare.composeapp.generated.resources.illustration_login
import divishare.composeapp.generated.resources.log_in
import divishare.composeapp.generated.resources.login_image_desc
import divishare.composeapp.generated.resources.login_or
import divishare.composeapp.generated.resources.password
import divishare.composeapp.generated.resources.session_expired
import divishare.composeapp.generated.resources.sign_up
import divishare.composeapp.generated.resources.welcome_aboard
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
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
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) {
        viewModel.sendIntent(LoginUiIntent.CheckOnboardingStatus)
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is LoginUiEffect.NavigateToOnboarding -> onNavigateToOnboarding()
                is LoginUiEffect.NavigateToHome -> onNavigateToHome()
                is LoginUiEffect.NavigateToForgotPassword -> onNavigateToForgotPassword(effect.email)
                is LoginUiEffect.NavigateToRegister -> onNavigateToRegister()
                is LoginUiEffect.OpenBrowser -> runCatching { uriHandler.openUri(effect.url) }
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

    state.joining?.let { email ->
        JoinAccountsDialog(
            email = email,
            isLoading = state.isLoading,
            onDismiss = { viewModel.sendIntent(LoginUiIntent.LeaveGoogle) },
            onJoin = { viewModel.sendIntent(LoginUiIntent.JoinGoogle(it)) }
        )
    }
}

/** Google is who they say they are, but here there is already an account with that email: its password says that it is theirs. */
@Composable
private fun JoinAccountsDialog(email: String, isLoading: Boolean, onDismiss: () -> Unit, onJoin: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    BrowserBackCloses(onDismiss)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.google_join_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
                Text(stringResource(Res.string.google_join_text, email))
                PasswordTextField(value = password, onValueChange = { password = it }, onDone = { if (password.isNotEmpty() && !isLoading) onJoin(password) })
            }
        },
        confirmButton = {
            TextButton(onClick = { onJoin(password) }, enabled = password.isNotEmpty() && !isLoading) {
                Text(stringResource(Res.string.google_join))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } }
    )
}

// How much of the height the picture takes at most
private const val HERO_SHARE = 0.5f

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
                    .heightIn(max = windowSize().height * HERO_SHARE)
            )
        }
    ) {
        if (state.hasExpired) {
            Surface(
                shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
                color = DiviShareTheme.colors.infoContainer,
                contentColor = DiviShareTheme.colors.onInfoContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = DiviShareDimens.SpacingMedium)
            ) {
                Text(
                    text = stringResource(Res.string.session_expired),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(DiviShareDimens.SpacingMedium)
                )
            }
        }
        Labeled(label = stringResource(Res.string.email)) {
            EmailTextField(value = state.email, onValueChange = { onIntent(LoginUiIntent.EmailChanged(it)) })
        }
        Labeled(label = stringResource(Res.string.password)) {
            PasswordTextField(
                value = state.password,
                onValueChange = { onIntent(LoginUiIntent.PasswordChanged(it)) },
                onDone = { if (state.isLoginButtonEnabled && !state.isLoading) onIntent(LoginUiIntent.SubmitLogin) }
            )
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        TextButtonBox(
            modifier = Modifier.widthIn(max = DiviShareDimens.FormMaxWidth).fillMaxWidth(),
            text = stringResource(Res.string.log_in),
            enabled = state.isLoginButtonEnabled && !state.isLoading,
            onClick = { onIntent(LoginUiIntent.SubmitLogin) }
        )
        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.padding(top = DiviShareDimens.SpacingSmall).width(180.dp))
        }

        if (state.isAtGoogle) {
            Text(
                text = stringResource(Res.string.google_waiting),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = DiviShareDimens.SpacingMedium)
            )
            TextButton(onClick = { onIntent(LoginUiIntent.LeaveGoogle) }) { Text(stringResource(Res.string.cancel)) }
        } else if (state.offersGoogle) {
            OrLine()
            GoogleButton(onClick = { onIntent(LoginUiIntent.UseGoogle) }, enabled = !state.isLoading)
        }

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
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(signUpAction.replace(' ', '\u00A0')) }
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Between the two ways in, so it is clear that one of them is enough. */
@Composable
private fun OrLine() = Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = DiviShareDimens.SpacingMedium),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
) {
    HorizontalDivider(Modifier.weight(1f))
    Text(
        text = stringResource(Res.string.login_or),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    HorizontalDivider(Modifier.weight(1f))
}

/** As Google wants it: its colours, light and dark, and its logo as it is (developers.google.com/identity/branding-guidelines). */
@Composable
private fun GoogleButton(onClick: () -> Unit, enabled: Boolean) {
    val isDark = DiviShareTheme.isDark
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = DiviShareDimens.ButtonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isDark) Color(0xFF131314) else Color.White,
            contentColor = if (isDark) Color(0xFFE3E3E3) else Color(0xFF1F1F1F)
        ),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF8E918F) else Color(0xFF747775))
    ) {
        Image(painterResource(Res.drawable.google_logo), contentDescription = null, modifier = Modifier.padding(end = 10.dp).size(20.dp))
        Text(stringResource(Res.string.google_continue), style = MaterialTheme.typography.labelLarge)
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