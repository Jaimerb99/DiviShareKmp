package com.jrb.divishare.presentation.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.CurrencyAmount
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.domain.model.Gender
import com.jrb.divishare.domain.model.approximateTotalCents
import com.jrb.divishare.domain.model.countryOf
import com.jrb.divishare.platform.ImagePicker
import com.jrb.divishare.platform.rememberImagePicker
import com.jrb.divishare.presentation.component.ApproximateAmount
import com.jrb.divishare.presentation.component.ChoiceChip
import com.jrb.divishare.presentation.component.FloatingBackButton
import com.jrb.divishare.presentation.component.flagOrCode
import com.jrb.divishare.presentation.component.FloatingBackSize
import com.jrb.divishare.presentation.component.DateBox
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.ui.platform.LocalLayoutDirection
import com.jrb.divishare.presentation.component.CustomAlertDialog
import divishare.composeapp.generated.resources.profile_photo_upload_desc
import com.jrb.divishare.presentation.component.DateDialog
import com.jrb.divishare.presentation.component.OtpDialog
import com.jrb.divishare.utils.isStrongPassword
import divishare.composeapp.generated.resources.logout_local_message
import divishare.composeapp.generated.resources.logout_message
import divishare.composeapp.generated.resources.logout_title
import divishare.composeapp.generated.resources.logout_local_title
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.InfoRow
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.DestructiveButton
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.PhoneTextField
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.approximateAmountText
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.birthday_label
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.email
import divishare.composeapp.generated.resources.gender_female
import divishare.composeapp.generated.resources.gender_label
import divishare.composeapp.generated.resources.gender_male
import divishare.composeapp.generated.resources.gender_other
import divishare.composeapp.generated.resources.gender_prefer_not_to_say
import divishare.composeapp.generated.resources.ic_camera_sheet
import divishare.composeapp.generated.resources.ic_image
import divishare.composeapp.generated.resources.name_label
import divishare.composeapp.generated.resources.name_no_parentheses
import divishare.composeapp.generated.resources.name_placeholder
import divishare.composeapp.generated.resources.phone_label
import divishare.composeapp.generated.resources.photo_choose_gallery
import divishare.composeapp.generated.resources.photo_sheet_title
import divishare.composeapp.generated.resources.photo_take
import divishare.composeapp.generated.resources.profile_change_photo_desc
import divishare.composeapp.generated.resources.profile_invalid_phone
import divishare.composeapp.generated.resources.profile_about
import divishare.composeapp.generated.resources.profile_edit
import divishare.composeapp.generated.resources.profile_logout
import divishare.composeapp.generated.resources.profile_no_expenses
import divishare.composeapp.generated.resources.profile_not_set
import divishare.composeapp.generated.resources.profile_stat_expenses
import divishare.composeapp.generated.resources.profile_stat_groups
import divishare.composeapp.generated.resources.profile_stat_people
import divishare.composeapp.generated.resources.profile_total_approx
import divishare.composeapp.generated.resources.profile_total_paid
import divishare.composeapp.generated.resources.profile_save
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val AvatarSize = 104.dp
private val AvatarRingWidth = 4.dp
private val CameraBadgeSize = 34.dp
private val ContentMaxWidth = 560.dp
private val HeaderActionHeight = 36.dp
private val HeaderTopPadding = 12.dp
private val EditIconSize = 16.dp
private const val AVATAR_THUMBNAIL_PX = 256
private const val SECONDARY_TEXT_ALPHA = 0.75f

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = koinViewModel(),
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToRecoverPassword: (email: String) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val picker = rememberImagePicker { viewModel.sendIntent(ProfileUiIntent.PhotoPicked(it)) }

    LaunchedEffect(Unit) {
        viewModel.sendIntent(ProfileUiIntent.LoadProfile)
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ProfileUiEffect.NavigateBack -> onBack()
                is ProfileUiEffect.NavigateToLogin -> onNavigateToLogin()
                is ProfileUiEffect.NavigateToRecoverPassword -> onNavigateToRecoverPassword(effect.email)
                // showFeedback suspends until dismissed, so it must not block the collector
                is ProfileUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
                is ProfileUiEffect.ShowSuccess -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.SUCCESS) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ProfileContent(state = state, picker = picker, showBackButton = showBackButton, onIntent = viewModel::sendIntent)
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@Composable
private fun ProfileContent(
    state: ProfileUiState,
    picker: ImagePicker,
    showBackButton: Boolean,
    onIntent: (ProfileUiIntent) -> Unit
) {
    // The screen is understood without a title: the way back floats over the content, which scrolls up to the status bar
    Scaffold(
        // Embedded in the home screen, the top is already handled by its toolbar
        contentWindowInsets = if (showBackButton) {
            ScaffoldDefaults.contentWindowInsets
        } else {
            ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Bottom)
        }
    ) { padding ->
        val direction = LocalLayoutDirection.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(direction),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(direction)
                )
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                return@BoxWithConstraints
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = DiviShareDimens.ScreenPadding,
                        top = if (showBackButton) FloatingBackSize + DiviShareDimens.SpacingSmall else DiviShareDimens.SpacingMedium,
                        end = DiviShareDimens.ScreenPadding,
                        bottom = DiviShareDimens.SpacingMedium + LocalBottomBarInset.current + padding.calculateBottomPadding()
                    ),
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge)
            ) {
                ProfileHeader(state = state, onIntent = onIntent)
                if (state.isLocalAccount) UnverifiedAccountCard(onActivate = { onIntent(ProfileUiIntent.ClickActivate) })
                StatsRow(state = state)
                TotalPaidCard(paid = state.stats.paidByCurrency, preferredCurrency = state.preferredCurrency, rates = state.rates)
                if (state.isEditing) {
                    EditSection(state = state, onIntent = onIntent)
                } else {
                    AboutCard(state = state)
                    DestructiveButton(text = stringResource(Res.string.profile_logout), onClick = { onIntent(ProfileUiIntent.ClickLogout) })
                }
            }

            if (showBackButton) {
                FloatingBackButton(
                    onBack = { onIntent(ProfileUiIntent.ClickBack) },
                    modifier = Modifier.align(Alignment.TopStart).padding(start = DiviShareDimens.SpacingSmall, top = DiviShareDimens.SpacingExtraSmall)
                )
            }
        }
    }

    if (state.showPhotoSheet) {
        PhotoSourceSheet(
            canTakePhoto = picker.canTakePhoto,
            onTakePhoto = {
                onIntent(ProfileUiIntent.DismissPhotoSheet)
                picker.takePhoto()
            },
            onChooseFromGallery = {
                onIntent(ProfileUiIntent.DismissPhotoSheet)
                picker.pickFromGallery()
            },
            onDismiss = { onIntent(ProfileUiIntent.DismissPhotoSheet) }
        )
    }

    DateDialog(
        showDatePicker = state.showDatePicker,
        onDateSelected = { onIntent(ProfileUiIntent.DateSelected(it)) },
        onDismiss = { onIntent(ProfileUiIntent.DismissDate) }
    )

    ActivationDialogs(state = state, onIntent = onIntent)

    if (state.showLogoutWarning) {
        CustomAlertDialog(
            title = stringResource(if (state.isLocalAccount) Res.string.logout_local_title else Res.string.logout_title),
            description = stringResource(if (state.isLocalAccount) Res.string.logout_local_message else Res.string.logout_message),
            icon = Icons.AutoMirrored.Filled.Logout,
            confirmText = stringResource(Res.string.profile_logout),
            destructive = state.isLocalAccount,
            onDismiss = { onIntent(ProfileUiIntent.DismissLogoutWarning) },
            onConfirm = { onIntent(ProfileUiIntent.ConfirmLogout) },
            onCancel = { onIntent(ProfileUiIntent.DismissLogoutWarning) }
        )
    }
}

@Composable
private fun ActivationDialogs(state: ProfileUiState, onIntent: (ProfileUiIntent) -> Unit) {
    val email = state.profile?.email.orEmpty()
    when (state.activation) {
        ActivationStep.None -> Unit
        ActivationStep.Password, ActivationStep.Merge -> {
            val isNew = state.activation == ActivationStep.Password
            ActivationPasswordDialog(
                email = email,
                isNewPassword = isNew,
                password = state.activationPassword,
                confirmation = state.activationConfirmation,
                canSubmit = if (isNew) {
                    isStrongPassword(state.activationPassword) && state.activationPassword == state.activationConfirmation
                } else {
                    state.activationPassword.isNotEmpty()
                },
                isLoading = state.isActivating,
                onPasswordChange = { onIntent(ProfileUiIntent.ActivationPasswordChanged(it)) },
                onConfirmationChange = { onIntent(ProfileUiIntent.ActivationConfirmationChanged(it)) },
                onSubmit = { onIntent(if (isNew) ProfileUiIntent.SubmitActivationPassword else ProfileUiIntent.SubmitMerge) },
                onDismiss = { onIntent(ProfileUiIntent.DismissActivation) }
            )
        }
        ActivationStep.Code -> OtpDialog(
            email = email,
            otpValue = state.activationPin,
            onOtpChange = { onIntent(ProfileUiIntent.ActivationPinChanged(it)) },
            onConfirm = { onIntent(ProfileUiIntent.SubmitActivationPin) },
            onDismiss = { onIntent(ProfileUiIntent.DismissActivation) },
            onResend = { onIntent(ProfileUiIntent.ResendActivationCode) },
            isLoading = state.isActivating
        )
        ActivationStep.EmailExists -> EmailExistsDialog(
            onMerge = { onIntent(ProfileUiIntent.ChooseMerge) },
            onRecoverPassword = { onIntent(ProfileUiIntent.ChooseRecoverPassword) },
            onDiscard = { onIntent(ProfileUiIntent.ChooseDiscardLocalData) },
            onDismiss = { onIntent(ProfileUiIntent.DismissActivation) }
        )
    }
}

// The card is colored and the picture overlaps its top edge; the ring takes the screen color so it reads as a cut-out
@Composable
private fun ProfileHeader(state: ProfileUiState, onIntent: (ProfileUiIntent) -> Unit) {
    val profile = state.profile
    // The lower half of the picture overlaps the card, so the name starts below it
    val belowPicture = (AvatarSize / 2 - HeaderTopPadding).coerceAtLeast(0.dp) + DiviShareDimens.SpacingMedium

    Box(modifier = Modifier.fillMaxWidth().padding(top = AvatarSize / 2)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DiviShareDimens.CornerRadiusLarge),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Column(
                modifier = Modifier.padding(start = DiviShareDimens.SpacingMedium, end = DiviShareDimens.SpacingMedium, top = HeaderTopPadding, bottom = DiviShareDimens.SpacingLarge),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(belowPicture))
                Text(
                    text = state.name.ifBlank { profile?.name.orEmpty() },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!state.isEditing) {
                    Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))
                    EditButton(onClick = { onIntent(ProfileUiIntent.ClickEdit) })
                }
            }
        }
        PhotoPicker(
            state = state,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = -AvatarSize / 2),
            onClick = { onIntent(ProfileUiIntent.ClickPhoto) },
            onRetryUpload = { onIntent(ProfileUiIntent.RetryPhotoUpload) }
        )
    }
}

@Composable
private fun EditButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(HeaderActionHeight),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = DiviShareDimens.SpacingSmall + DiviShareDimens.SpacingExtraSmall),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
            contentColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(EditIconSize))
        Spacer(modifier = Modifier.width(DiviShareDimens.SpacingExtraSmall))
        Text(text = stringResource(Res.string.profile_edit), style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun PhotoPicker(state: ProfileUiState, modifier: Modifier, onClick: () -> Unit, onRetryUpload: () -> Unit) {
    val profile = state.profile
    // The badge sits on the edge of the picture, so only the picture is clipped, never the badge
    Box(modifier = modifier.size(AvatarSize)) {
        Box(
            modifier = Modifier
                .size(AvatarSize)
                .border(AvatarRingWidth, MaterialTheme.colorScheme.background, CircleShape)
                .padding(AvatarRingWidth)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            ProfileAvatar(
                name = state.name.ifBlank { profile?.name.orEmpty() },
                colorKey = profile?.id.orEmpty(),
                size = AvatarSize - AvatarRingWidth * 2,
                photo = state.ownAvatar ?: profile?.avatarUrl?.let { thumbnailUrl(it, AVATAR_THUMBNAIL_PX) }
            )
            if (state.isUploadingPhoto) CircularProgressIndicator()
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(CameraBadgeSize)
                .border(AvatarRingWidth / 2, MaterialTheme.colorScheme.background, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_camera_sheet),
                contentDescription = stringResource(Res.string.profile_change_photo_desc),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        // The picture is only on this device: the badge on the other side lets the person try to upload it
        if (state.isPhotoPending && !state.isUploadingPhoto) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(CameraBadgeSize)
                    .border(AvatarRingWidth / 2, MaterialTheme.colorScheme.background, CircleShape)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
                    .clickable(onClick = onRetryUpload),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = stringResource(Res.string.profile_photo_upload_desc),
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StatsRow(state: ProfileUiState) {
    val stats = state.stats
    Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        StatTile(value = stats.groupCount.toString(), label = stringResource(Res.string.profile_stat_groups), modifier = Modifier.weight(1f))
        StatTile(value = stats.expensesPaid.toString(), label = stringResource(Res.string.profile_stat_expenses), modifier = Modifier.weight(1f))
        StatTile(value = stats.peopleCount.toString(), label = stringResource(Res.string.profile_stat_people), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = DiviShareDimens.SpacingMedium, horizontal = DiviShareDimens.SpacingSmall).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TotalPaidCard(paid: List<CurrencyAmount>, preferredCurrency: String, rates: ExchangeRates?) {
    SectionCard(title = stringResource(Res.string.profile_total_paid)) {
        if (paid.isEmpty()) {
            Text(
                text = stringResource(Res.string.profile_no_expenses),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        paid.forEach { amount ->
            Column {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = amount.cents.formatCents(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
                    Text(
                        text = amount.currency,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                approximateAmountText(amount.cents, amount.currency, preferredCurrency, rates)?.let { ApproximateAmount(it) }
            }
        }
        // With several currencies a single figure helps; it only shows when every one of them can be converted
        val total = if (paid.size > 1) paid.approximateTotalCents(rates, preferredCurrency) else null
        if (total != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = stringResource(Res.string.profile_total_approx, total.formatCents(), preferredCurrency),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AboutCard(state: ProfileUiState) {
    val notSet = stringResource(Res.string.profile_not_set)
    val country = countryOf(state.countryIso)
    SectionCard(title = stringResource(Res.string.profile_about)) {
        InfoRow(label = stringResource(Res.string.email), value = state.profile?.email.orEmpty().ifBlank { notSet })
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow(
            label = stringResource(Res.string.phone_label),
            value = state.phone.takeIf { it.isNotBlank() }?.let { "${flagOrCode(country.isoCode)} ${country.dialPrefix} $it" } ?: notSet
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow(label = stringResource(Res.string.birthday_label), value = state.birthDate.ifBlank { notSet })
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow(label = stringResource(Res.string.gender_label), value = state.gender?.let { stringResource(it.label()) } ?: notSet)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

// Editing replaces the read-only card: the form is only on screen while the person is changing something
@Composable
private fun EditSection(state: ProfileUiState, onIntent: (ProfileUiIntent) -> Unit) {
    SectionCard(title = stringResource(Res.string.profile_edit)) {
        ProfileForm(state = state, onIntent = onIntent)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        TextButton(modifier = Modifier.weight(1f), onClick = { onIntent(ProfileUiIntent.ClickCancelEdit) }) {
            Text(text = stringResource(Res.string.cancel))
        }
        TextButtonBox(
            modifier = Modifier.weight(2f),
            text = stringResource(Res.string.profile_save),
            enabled = state.hasChanges && !state.isSaving && !state.isNameInvalid && !state.isPhoneInvalid,
            fontSize = 18,
            onClick = { onIntent(ProfileUiIntent.ClickSave) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileForm(state: ProfileUiState, onIntent: (ProfileUiIntent) -> Unit) {
    Labeled(label = stringResource(Res.string.name_label)) {
        NameTextField(
            value = state.name,
            onValueChange = { onIntent(ProfileUiIntent.NameChanged(it)) },
            placeholder = stringResource(Res.string.name_placeholder)
        )
        if (state.isNameInvalid) ErrorText(stringResource(Res.string.name_no_parentheses))
    }
    Labeled(label = stringResource(Res.string.phone_label)) {
        PhoneTextField(
            country = countryOf(state.countryIso),
            phoneValue = state.phone,
            onCountryChange = { onIntent(ProfileUiIntent.CountryChanged(it.isoCode)) },
            onPhoneNumberChange = { onIntent(ProfileUiIntent.PhoneChanged(it)) }
        )
        if (state.isPhoneInvalid) ErrorText(stringResource(Res.string.profile_invalid_phone))
    }
    Labeled(label = stringResource(Res.string.birthday_label)) {
        DateBox(dateText = state.birthDate, onClick = { onIntent(ProfileUiIntent.ClickDate) })
    }
    Labeled(label = stringResource(Res.string.gender_label)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            Gender.entries.forEach { gender ->
                ChoiceChip(
                    text = stringResource(gender.label()),
                    selected = state.gender == gender,
                    onClick = { onIntent(ProfileUiIntent.GenderSelected(gender)) }
                )
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = DiviShareDimens.SpacingExtraSmall, top = DiviShareDimens.SpacingExtraSmall)
    )
}

private fun Gender.label(): StringResource = when (this) {
    Gender.MALE -> Res.string.gender_male
    Gender.FEMALE -> Res.string.gender_female
    Gender.OTHER -> Res.string.gender_other
    Gender.PREFER_NOT_TO_SAY -> Res.string.gender_prefer_not_to_say
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoSourceSheet(
    canTakePhoto: Boolean,
    onTakePhoto: () -> Unit,
    onChooseFromGallery: () -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(Res.string.photo_sheet_title)
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = DiviShareDimens.SpacingLarge)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = DiviShareDimens.ScreenPadding, vertical = DiviShareDimens.SpacingSmall)
            )
            if (canTakePhoto) {
                PhotoSourceRow(Res.drawable.ic_camera_sheet, Res.string.photo_take, onTakePhoto)
            }
            PhotoSourceRow(Res.drawable.ic_image, Res.string.photo_choose_gallery, onChooseFromGallery)
        }
    }
}

@Composable
private fun PhotoSourceRow(
    icon: org.jetbrains.compose.resources.DrawableResource,
    title: StringResource,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DiviShareDimens.ScreenPadding, vertical = DiviShareDimens.SpacingMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text = stringResource(title), style = MaterialTheme.typography.bodyLarge)
    }
}
