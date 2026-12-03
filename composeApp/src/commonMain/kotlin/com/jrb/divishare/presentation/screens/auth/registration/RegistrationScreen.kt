package com.jrb.divishare.presentation.screens.auth.registration

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch

@Composable
fun RegistrationScreen(
    viewModel: RegistrationViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is RegistrationUiEffect.NavigateToHome -> onNavigateToHome()
                is RegistrationUiEffect.ShowError -> this@LaunchedEffect.launch {
                    snackbarHostState.showFeedback(
                        effect.message,
                        FeedbackType.ERROR
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RegistrationContent(state = state, onIntent = { viewModel.sendIntent(it) }, onBack = onBack)
        FeedbackSnackbarHost(snackbarHostState)
    }

    if (state.isDatePickerVisible) {
        DateDialog(showDatePicker = true, onDateSelected = { viewModel.sendIntent(RegistrationUiIntent.DateSelected(it)) }, onDismiss = { viewModel.sendIntent(RegistrationUiIntent.DismissDatePicker) })
    }
}

@Composable
fun RegistrationContent(state: RegistrationUiState, onIntent: (RegistrationUiIntent) -> Unit, onBack: () -> Unit) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current

    Scaffold(
        modifier = Modifier
            .background(color = MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) },
        topBar = { BackToolbar(title = stringResource(Res.string.create_account), onBack = onBack) }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(paddingValues).imePadding()
        ) {
            if (maxWidth >= 800.dp) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 40.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Labeled(stringResource(Res.string.name_label)) { NameTextField( value = state.name, onValueChange =  { onIntent(RegistrationUiIntent.NameChanged(it)) }, placeholder =  stringResource(Res.string.name_placeholder)) }
                            Labeled(stringResource(Res.string.phone_label)) { PhoneTextField(state.phonePrefix, state.phoneNumber, { onIntent(RegistrationUiIntent.PhonePrefixChanged(it)) }, { onIntent(RegistrationUiIntent.PhoneNumberChanged(it)) }) }
                            Labeled(stringResource(Res.string.password)) { PasswordTextField(state.password, { onIntent(RegistrationUiIntent.PasswordChanged(it)) }) }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Labeled(stringResource(Res.string.email)) { EmailTextField(state.email, { onIntent(RegistrationUiIntent.EmailChanged(it)) }) }
                            Labeled(stringResource(Res.string.birthday_label)) { DateBox(state.birthDate, { onIntent(RegistrationUiIntent.ClickDateBox) }) }
                            Labeled(stringResource(Res.string.confirm_password_label)) { PasswordTextField(state.confirmPassword, { onIntent(RegistrationUiIntent.ConfirmPasswordChanged(it)) }) }
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(Res.string.terms_agreement_part1))
                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append(stringResource(Res.string.terms_agreement_bold)) }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButtonBox(modifier = Modifier.width(200.dp).height(DiviShareDimens.ButtonHeight), text = stringResource(Res.string.sign_up_button), enabled = state.isRegisterButtonEnabled, onClick = { onIntent(RegistrationUiIntent.SubmitRegistration) })
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = DiviShareDimens.ScreenPadding).verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
                    Labeled(stringResource(Res.string.name_label)) { NameTextField( value = state.name, onValueChange =  { onIntent(RegistrationUiIntent.NameChanged(it)) }, placeholder =  stringResource(Res.string.name_placeholder)) }
                    Labeled(stringResource(Res.string.email)) { EmailTextField(state.email, { onIntent(RegistrationUiIntent.EmailChanged(it)) }) }
                    Labeled(stringResource(Res.string.phone_label)) { PhoneTextField(state.phonePrefix, state.phoneNumber, { onIntent(RegistrationUiIntent.PhonePrefixChanged(it)) }, { onIntent(RegistrationUiIntent.PhoneNumberChanged(it)) }) }
                    Labeled(stringResource(Res.string.birthday_label)) { DateBox(state.birthDate, { onIntent(RegistrationUiIntent.ClickDateBox) }) }
                    Labeled(stringResource(Res.string.password)) { PasswordTextField(state.password, { onIntent(RegistrationUiIntent.PasswordChanged(it)) }) }
                    Labeled(stringResource(Res.string.confirm_password_label)) { PasswordTextField(state.confirmPassword, { onIntent(RegistrationUiIntent.ConfirmPasswordChanged(it)) }) }
                    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingExtraLarge))
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(Res.string.terms_agreement_part1))
                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append(stringResource(Res.string.terms_agreement_bold)) }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = DiviShareDimens.SpacingLarge)
                    )
                    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
                    TextButtonBox(modifier = Modifier.width(180.dp).height(DiviShareDimens.ButtonHeight), text = stringResource(Res.string.sign_up_button), enabled = state.isRegisterButtonEnabled, onClick = { onIntent(RegistrationUiIntent.SubmitRegistration) })
                    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingExtraLarge))
                }
            }
        }
    }
}
// --- PREVIEWS ---
@Preview(showBackground = true, name = "Portrait")
@Composable
private fun RegistrationScreenPreview() {
    DiviShareTheme {
        RegistrationContent(
            state = RegistrationUiState(
                name = "Ana Rodríguez",
                email = "Ana@example.com",
                phonePrefix = "+34",
                phoneNumber = "600 000 000",
                birthDate = "1995-05-20",
                isRegisterButtonEnabled = true
            ),
            onIntent = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 400, name = "Landscape / Desktop")
@Composable
private fun RegistrationScreenLandscapePreview() {
    DiviShareTheme {
        RegistrationContent(
            state = RegistrationUiState(
                name = "Ana Rodríguez",
                email = "Ana@example.com",
                phonePrefix = "+34",
                phoneNumber = "600 000 000",
                birthDate = "1995-05-20",
                isRegisterButtonEnabled = true
            ),
            onIntent = {},
            onBack = {}
        )
    }
}