package com.jrb.divishare.presentation.screens.auth.registration

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.domain.model.countryOf
import com.jrb.divishare.presentation.component.AdaptiveScreen
import com.jrb.divishare.presentation.component.BackToolbar
import com.jrb.divishare.presentation.component.CustomAlertDialog
import com.jrb.divishare.presentation.component.DateBox
import com.jrb.divishare.presentation.component.DateDialog
import com.jrb.divishare.presentation.component.EmailTextField
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.OtpDialog
import com.jrb.divishare.presentation.component.PasswordRequirements
import com.jrb.divishare.presentation.component.PasswordTextField
import com.jrb.divishare.presentation.component.PhoneTextField
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.birthday_label
import divishare.composeapp.generated.resources.confirm_password_label
import divishare.composeapp.generated.resources.create_account
import divishare.composeapp.generated.resources.email
import divishare.composeapp.generated.resources.name_label
import divishare.composeapp.generated.resources.name_placeholder
import divishare.composeapp.generated.resources.offline_signup_message
import divishare.composeapp.generated.resources.offline_signup_title
import divishare.composeapp.generated.resources.optional_field
import divishare.composeapp.generated.resources.password
import divishare.composeapp.generated.resources.phone_label
import divishare.composeapp.generated.resources.privacy_policy
import divishare.composeapp.generated.resources.sign_up_button
import divishare.composeapp.generated.resources.terms_agreement_and
import divishare.composeapp.generated.resources.terms_agreement_part1
import divishare.composeapp.generated.resources.terms_of_use
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RegistrationScreen(
    viewModel: RegistrationViewModel = koinViewModel(),
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is RegistrationUiEffect.NavigateToHome -> onNavigateToHome()
                // showFeedback suspends until dismissed, so it must not block the collector
                is RegistrationUiEffect.ShowError -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR)
                }
                is RegistrationUiEffect.ShowMessage -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.SUCCESS)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RegistrationContent(state = state, onIntent = viewModel::sendIntent, onBack = onBack)
        FeedbackSnackbarHost(snackbarHostState)
    }

    if (state.showOfflinePrompt) {
        CustomAlertDialog(
            title = stringResource(Res.string.offline_signup_title),
            description = stringResource(Res.string.offline_signup_message),
            onDismiss = { viewModel.sendIntent(RegistrationUiIntent.DismissOffline) },
            onConfirm = { viewModel.sendIntent(RegistrationUiIntent.ConfirmOffline) },
            onCancel = { viewModel.sendIntent(RegistrationUiIntent.DismissOffline) }
        )
    }

    if (state.showVerification) {
        OtpDialog(
            email = state.email.trim(),
            otpValue = state.pin,
            onOtpChange = { viewModel.sendIntent(RegistrationUiIntent.PinChanged(it)) },
            onConfirm = { viewModel.sendIntent(RegistrationUiIntent.SubmitPin) },
            onDismiss = { viewModel.sendIntent(RegistrationUiIntent.DismissVerification) },
            onResend = { viewModel.sendIntent(RegistrationUiIntent.ResendCode) },
            isLoading = state.isLoading,
            shakeTrigger = state.pinErrorCount
        )
    }

    DateDialog(
        showDatePicker = state.isDatePickerVisible,
        onDateSelected = { viewModel.sendIntent(RegistrationUiIntent.DateSelected(it)) },
        onDismiss = { viewModel.sendIntent(RegistrationUiIntent.DismissDatePicker) }
    )
}

@Composable
private fun RegistrationContent(
    state: RegistrationUiState,
    onIntent: (RegistrationUiIntent) -> Unit,
    onBack: () -> Unit
) {
    val termsIntro = stringResource(Res.string.terms_agreement_part1)
    val termsAnd = stringResource(Res.string.terms_agreement_and)
    val termsLink = stringResource(Res.string.terms_of_use)
    val privacyLink = stringResource(Res.string.privacy_policy)
    val linkStyles = TextLinkStyles(SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline))

    AdaptiveScreen(
        topBar = { BackToolbar(title = stringResource(Res.string.create_account), onBack = onBack) }
    ) {
        Labeled(label = stringResource(Res.string.name_label)) {
            NameTextField(
                value = state.name,
                onValueChange = { onIntent(RegistrationUiIntent.NameChanged(it)) },
                placeholder = stringResource(Res.string.name_placeholder)
            )
        }
        Labeled(label = stringResource(Res.string.email)) {
            EmailTextField(value = state.email, onValueChange = { onIntent(RegistrationUiIntent.EmailChanged(it)) })
        }
        Labeled(label = stringResource(Res.string.optional_field, stringResource(Res.string.phone_label))) {
            PhoneTextField(
                country = countryOf(state.phoneCountryIso),
                phoneValue = state.phoneNumber,
                onCountryChange = { onIntent(RegistrationUiIntent.PhoneCountryChanged(it.isoCode)) },
                onPhoneNumberChange = { onIntent(RegistrationUiIntent.PhoneNumberChanged(it)) }
            )
        }
        Labeled(label = stringResource(Res.string.optional_field, stringResource(Res.string.birthday_label))) {
            DateBox(dateText = state.birthDate, onClick = { onIntent(RegistrationUiIntent.ClickDateBox) })
        }
        Labeled(label = stringResource(Res.string.password)) {
            PasswordTextField(
                value = state.password,
                onValueChange = { onIntent(RegistrationUiIntent.PasswordChanged(it)) }
            )
        }
        PasswordRequirements(password = state.password, showErrors = state.showPasswordErrors)
        Labeled(label = stringResource(Res.string.confirm_password_label)) {
            PasswordTextField(
                value = state.confirmPassword,
                onValueChange = { onIntent(RegistrationUiIntent.ConfirmPasswordChanged(it)) }
            )
        }

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        Text(
            text = buildAnnotatedString {
                append(termsIntro)
                withLink(LinkAnnotation.Url(ApiConfig.TERMS_URL, linkStyles)) { append(termsLink) }
                append(" $termsAnd ")
                withLink(LinkAnnotation.Url(ApiConfig.PRIVACY_URL, linkStyles)) { append(privacyLink) }
                append(".")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))

        TextButtonBox(
            modifier = Modifier.widthIn(max = DiviShareDimens.FormMaxWidth).fillMaxWidth(),
            text = stringResource(Res.string.sign_up_button),
            enabled = state.isRegisterButtonEnabled && !state.isLoading,
            onClick = { onIntent(RegistrationUiIntent.SubmitRegistration) }
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
    }
}

private val PreviewState = RegistrationUiState(
    name = "Ana Rodríguez",
    email = "ana@example.com",
    phoneNumber = "600000000",
    birthDate = "20/05/1995",
    isRegisterButtonEnabled = true
)

@Composable
private fun RegistrationPreviewContent(darkTheme: Boolean = false) {
    DiviShareTheme(darkTheme = darkTheme) {
        RegistrationContent(state = PreviewState, onIntent = {}, onBack = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "Compact")
@Composable
private fun RegistrationCompactPreview() = RegistrationPreviewContent()

@Preview(showBackground = true, widthDp = 900, heightDp = 700, name = "Expanded")
@Composable
private fun RegistrationExpandedPreview() = RegistrationPreviewContent()

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "Compact dark")
@Composable
private fun RegistrationDarkPreview() = RegistrationPreviewContent(darkTheme = true)