package com.jrb.divishare.presentation.screens.auth.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.component.EmailTextField
import com.jrb.divishare.presentation.component.LoginToolbar
import com.jrb.divishare.presentation.component.PasswordTextField
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    viewModel: LoginViewModel = koinViewModel(),
    onNavigateToOnboarding: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is LoginUiEffect.NavigateToOnboarding -> onNavigateToOnboarding()
                is LoginUiEffect.NavigateToHome -> onNavigateToHome()
                is LoginUiEffect.NavigateToForgotPassword -> onNavigateToForgotPassword()
                is LoginUiEffect.NavigateToRegister -> onNavigateToRegister()
                is LoginUiEffect.ShowError -> this@LaunchedEffect.launch {
                    snackbarHostState.showFeedback(
                        effect.message,
                        FeedbackType.ERROR
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.sendIntent(LoginUiIntent.CheckOnboardingStatus)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!state.isCheckingOnboarding) {
            LoginContent(
                state = state,
                onIntent = { viewModel.sendIntent(it) }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        }
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@Composable
fun LoginContent(
    state: LoginUiState,
    onIntent: (LoginUiIntent) -> Unit
) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }

    Scaffold(
        modifier = Modifier
            .background(color = MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
            .padding(WindowInsets.systemBars.asPaddingValues()),
        topBar = { LoginToolbar() }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            if (maxWidth >= 800.dp) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(Res.string.welcome_aboard),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(32.dp))
                        Image(
                            painter = painterResource(resource = Res.drawable.logini_image),
                            contentDescription = stringResource(Res.string.login_image_desc),
                            modifier = Modifier.fillMaxWidth(0.8f),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(scrollState),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(Res.string.email), modifier = Modifier.padding(start = 5.dp))
                            EmailTextField(state.email, { onIntent(LoginUiIntent.EmailChanged(it)) })

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(stringResource(Res.string.password), modifier = Modifier.padding(start = 5.dp))
                            PasswordTextField(state.password, { onIntent(LoginUiIntent.PasswordChanged(it)) }, false)
                        }

                        Spacer(modifier = Modifier.height(40.dp))

                        TextButtonBox(
                            modifier = Modifier.width(180.dp).height(40.dp),
                            text = stringResource(Res.string.log_in),
                            enabled = state.isLoginButtonEnabled,
                            onClick = { onIntent(LoginUiIntent.SubmitLogin) }
                        )

                        Spacer(modifier = Modifier.height(25.dp))

                        Text(
                            text = stringResource(Res.string.forgot_password),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = DiviShareTheme.colors.info,
                            modifier = Modifier.clickable(interactionSource = interactionSource, indication = null) { onIntent(LoginUiIntent.ClickForgotPassword) }
                        )

                        Spacer(modifier = Modifier.height(40.dp))

                        Text(
                            text = buildAnnotatedString {
                                append(stringResource(Res.string.dont_have_account))
                                withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                    append(stringResource(Res.string.sign_up))
                                }
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.clickable(interactionSource = interactionSource, indication = null) { onIntent(LoginUiIntent.ClickSignUp) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(scrollState)
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))
                    Text(
                        text = stringResource(Res.string.welcome_aboard),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.weight(0.2f))
                    Image(
                        painter = painterResource(resource = Res.drawable.logini_image),
                        contentDescription = stringResource(Res.string.login_image_desc),
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Crop
                    )
                    Text(stringResource(Res.string.email), modifier = Modifier.padding(start = 5.dp))
                    EmailTextField(state.email, { onIntent(LoginUiIntent.EmailChanged(it)) })
                    Spacer(modifier = Modifier.weight(0.1f))
                    Text(stringResource(Res.string.password), modifier = Modifier.padding(start = 5.dp))
                    PasswordTextField(state.password, { onIntent(LoginUiIntent.PasswordChanged(it)) }, false)
                    Spacer(modifier = Modifier.weight(0.3f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        TextButtonBox(Modifier.width(180.dp).height(40.dp), stringResource(Res.string.log_in), state.isLoginButtonEnabled, ){ onIntent(LoginUiIntent.SubmitLogin) }
                        Spacer(modifier = Modifier.height(25.dp))
                        Text(stringResource(Res.string.forgot_password), color = DiviShareTheme.colors.info, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.clickable(interactionSource = interactionSource, indication = null) { onIntent(LoginUiIntent.ClickForgotPassword) })
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(Res.string.dont_have_account))
                            withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(stringResource(Res.string.sign_up)) }
                        },
                        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp).clickable(interactionSource = interactionSource, indication = null) { onIntent(LoginUiIntent.ClickSignUp) }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 400, name = "Landscape / Desktop")
@Composable
private fun LoginScreenLandscapePreview() {
    DiviShareTheme { LoginContent(state = LoginUiState(email = "", password = ""), onIntent = {}) }
}

@Preview(showBackground = true, name = "Mobile")
@Composable
private fun LoginScreenPreview() {
    DiviShareTheme { LoginContent(state = LoginUiState(email = "", password = ""), onIntent = {}) }
}