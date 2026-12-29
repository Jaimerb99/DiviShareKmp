package com.jrb.divishare.presentation.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.APP_VERSION
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.domain.model.ThemeMode
import com.jrb.divishare.platform.rememberDeviceLock
import com.jrb.divishare.presentation.component.CurrencySelector
import com.jrb.divishare.presentation.component.CustomAlertDialog
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.NoticesControl
import com.jrb.divishare.presentation.component.rememberNoticesControl
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.component.windowSize
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.paletteOf
import com.jrb.divishare.presentation.theme.themeVariantOf
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.ic_version
import divishare.composeapp.generated.resources.illustration_deleted
import divishare.composeapp.generated.resources.illustration_security
import divishare.composeapp.generated.resources.notices_hint
import divishare.composeapp.generated.resources.notices_test
import divishare.composeapp.generated.resources.notices_title
import divishare.composeapp.generated.resources.privacy_policy
import divishare.composeapp.generated.resources.settings_account
import divishare.composeapp.generated.resources.settings_change_password
import divishare.composeapp.generated.resources.settings_change_password_confirm
import divishare.composeapp.generated.resources.settings_change_password_hint
import divishare.composeapp.generated.resources.settings_continue
import divishare.composeapp.generated.resources.settings_currency
import divishare.composeapp.generated.resources.settings_currency_hint
import divishare.composeapp.generated.resources.settings_delete_account
import divishare.composeapp.generated.resources.settings_delete_account_action
import divishare.composeapp.generated.resources.settings_delete_account_confirm
import divishare.composeapp.generated.resources.settings_delete_account_hint
import divishare.composeapp.generated.resources.settings_legal
import divishare.composeapp.generated.resources.settings_lock
import divishare.composeapp.generated.resources.settings_lock_hint
import divishare.composeapp.generated.resources.settings_preferences
import divishare.composeapp.generated.resources.settings_previous_names
import divishare.composeapp.generated.resources.settings_previous_names_hint
import divishare.composeapp.generated.resources.settings_privacy_hint
import divishare.composeapp.generated.resources.settings_sync_indicator
import divishare.composeapp.generated.resources.settings_sync_indicator_hint
import divishare.composeapp.generated.resources.settings_terms_hint
import divishare.composeapp.generated.resources.settings_theme
import divishare.composeapp.generated.resources.settings_version
import divishare.composeapp.generated.resources.terms_of_use
import divishare.composeapp.generated.resources.theme_dark
import divishare.composeapp.generated.resources.theme_dracula
import divishare.composeapp.generated.resources.theme_light
import divishare.composeapp.generated.resources.theme_paper
import divishare.composeapp.generated.resources.theme_system
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ContentMaxWidth = 560.dp
private val VersionIconSize = 18.dp

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    onNavigateToChangePassword: (email: String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is SettingsUiEffect.NavigateToChangePassword -> onNavigateToChangePassword(effect.email)
                is SettingsUiEffect.NavigateToLogin -> onNavigateToLogin()
                // showFeedback suspends until dismissed, so it must not block the collector
                is SettingsUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val scope = rememberCoroutineScope()
        SettingsContent(
            state = state,
            onIntent = viewModel::sendIntent,
            notices = rememberNoticesControl { text, type -> scope.launch { snackbarHostState.showFeedback(text, type) } }
        )
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@Composable
private fun SettingsContent(state: SettingsUiState, onIntent: (SettingsUiIntent) -> Unit, notices: NoticesControl) {
    val deviceLock = rememberDeviceLock()
    val lockReason = stringResource(Res.string.settings_lock)
    val uriHandler = LocalUriHandler.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = DiviShareDimens.ScreenPadding,
                    top = DiviShareDimens.SpacingMedium,
                    end = DiviShareDimens.ScreenPadding,
                    bottom = DiviShareDimens.SpacingMedium + LocalBottomBarInset.current
                ),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge)
        ) {
            SettingsSection(title = stringResource(Res.string.settings_preferences)) {
                SettingsRow(
                    title = stringResource(Res.string.settings_currency),
                    hint = stringResource(Res.string.settings_currency_hint),
                    onClick = { onIntent(SettingsUiIntent.ClickCurrency) }
                ) {
                    CurrencySelector(
                        currency = state.settings.defaultCurrency,
                        currencies = state.currencies,
                        expanded = state.showCurrencyPicker,
                        title = stringResource(Res.string.settings_currency),
                        note = stringResource(Res.string.settings_currency_hint),
                        noteIcon = Icons.Default.Info,
                        onOpen = { onIntent(SettingsUiIntent.ClickCurrency) },
                        onSelect = { onIntent(SettingsUiIntent.CurrencySelected(it)) },
                        onDismiss = { onIntent(SettingsUiIntent.DismissCurrencyPicker) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ThemeModeRow(selected = state.settings.themeMode, onSelect = { onIntent(SettingsUiIntent.ThemeModeSelected(it)) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    title = stringResource(Res.string.settings_previous_names),
                    hint = stringResource(Res.string.settings_previous_names_hint),
                    checked = state.settings.showPreviousNames,
                    onClick = { onIntent(SettingsUiIntent.PreviousNamesToggled(!state.settings.showPreviousNames)) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    title = stringResource(Res.string.settings_sync_indicator),
                    hint = stringResource(Res.string.settings_sync_indicator_hint),
                    checked = state.settings.showSyncIndicator,
                    onClick = { onIntent(SettingsUiIntent.SyncIndicatorToggled(!state.settings.showSyncIndicator)) }
                )
                if (notices.isAvailable && !state.isLocalAccount) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = stringResource(Res.string.notices_title),
                        hint = stringResource(Res.string.notices_hint),
                        checked = notices.isOn,
                        enabled = !notices.isBusy,
                        onClick = { notices.change(!notices.isOn) }
                    )
                    if (notices.isOn && notices.canTest) {
                        TextButton(onClick = notices.test, enabled = !notices.isBusy, modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingSmall)) {
                            Text(stringResource(Res.string.notices_test))
                        }
                    }
                }
                if (deviceLock != null) {
                    // To turn it off it has to be them, or it would be of no use
                    val toggle: () -> Unit = { deviceLock.ask(lockReason) { isThem -> if (isThem) onIntent(SettingsUiIntent.LockToggled(!state.settings.lockApp)) } }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        title = lockReason,
                        hint = stringResource(Res.string.settings_lock_hint),
                        checked = state.settings.lockApp,
                        onClick = toggle
                    )
                }
            }

            SettingsSection(title = stringResource(Res.string.settings_account)) {
                SettingsRow(
                    title = stringResource(Res.string.settings_change_password),
                    hint = stringResource(Res.string.settings_change_password_hint),
                    onClick = { onIntent(SettingsUiIntent.ClickChangePassword) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    title = stringResource(Res.string.settings_delete_account),
                    hint = stringResource(Res.string.settings_delete_account_hint),
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { onIntent(SettingsUiIntent.ClickDeleteAccount) }
                )
            }

            SettingsSection(title = stringResource(Res.string.settings_legal)) {
                SettingsRow(
                    title = stringResource(Res.string.privacy_policy),
                    hint = stringResource(Res.string.settings_privacy_hint),
                    onClick = { uriHandler.openUri(ApiConfig.PRIVACY_URL) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    title = stringResource(Res.string.terms_of_use),
                    hint = stringResource(Res.string.settings_terms_hint),
                    onClick = { uriHandler.openUri(ApiConfig.TERMS_URL) }
                )
            }

            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_version),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(VersionIconSize)
                )
                Text(
                    text = stringResource(Res.string.settings_version, APP_VERSION),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (state.showPasswordConfirmation) {
        CustomAlertDialog(
            title = stringResource(Res.string.settings_change_password),
            icon = Icons.Default.Lock,
            illustration = Res.drawable.illustration_security,
            confirmText = stringResource(Res.string.settings_continue),
            description = stringResource(Res.string.settings_change_password_confirm),
            onDismiss = { onIntent(SettingsUiIntent.DismissPasswordConfirmation) },
            onConfirm = { onIntent(SettingsUiIntent.ConfirmChangePassword) },
            onCancel = { onIntent(SettingsUiIntent.DismissPasswordConfirmation) }
        )
    }

    if (state.showDeleteAccountConfirmation) {
        CustomAlertDialog(
            title = stringResource(Res.string.settings_delete_account),
            icon = Icons.Default.DeleteForever,
            illustration = Res.drawable.illustration_deleted,
            confirmText = stringResource(Res.string.settings_delete_account_action),
            description = stringResource(Res.string.settings_delete_account_confirm),
            destructive = true,
            onDismiss = { onIntent(SettingsUiIntent.DismissDeleteAccount) },
            onConfirm = { onIntent(SettingsUiIntent.ConfirmDeleteAccount) },
            onCancel = { onIntent(SettingsUiIntent.DismissDeleteAccount) }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingExtraSmall)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column { content() }
        }
    }
}

private val SwatchMaxWidth = 96.dp
private val SwatchHeight = 48.dp
private val SwatchDotSize = 14.dp
private val SwatchBarHeight = 6.dp

private fun ThemeMode.label(): StringResource = when (this) {
    ThemeMode.SYSTEM -> Res.string.theme_system
    ThemeMode.LIGHT -> Res.string.theme_light
    ThemeMode.DARK -> Res.string.theme_dark
    ThemeMode.DRACULA -> Res.string.theme_dracula
    ThemeMode.PAPER -> Res.string.theme_paper
}

@OptIn(ExperimentalLayoutApi::class)
// Following the system, the opposite of the system, and the themes that do not depend on it
@Composable
private fun ThemeModeRow(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val systemIsDark = isSystemInDarkTheme()
    val opposite = if (systemIsDark) ThemeMode.LIGHT else ThemeMode.DARK
    // A fixed choice equal to the system one looks the same as following it
    val shown = if (selected == ThemeMode.SYSTEM || selected == (if (systemIsDark) ThemeMode.DARK else ThemeMode.LIGHT)) ThemeMode.SYSTEM else selected
    Column(
        modifier = Modifier.fillMaxWidth().padding(DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        Text(text = stringResource(Res.string.settings_theme), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        FlowRow(
            // With large letters the names do not fit four in a row
            maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.3f || windowSize().width < 320.dp) 2 else 4,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            listOf(ThemeMode.SYSTEM, opposite, ThemeMode.DRACULA, ThemeMode.PAPER).forEach { mode ->
                ThemeSwatch(
                    label = stringResource(mode.label()),
                    palette = paletteOf(themeVariantOf(mode, systemIsDark)),
                    selected = mode == shown,
                    onClick = { onSelect(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// A miniature of the theme: its background with the accent and two surfaces, pressable
@Composable
private fun ThemeSwatch(label: String, palette: ColorScheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
        Surface(
            selected = selected,
            onClick = onClick,
            modifier = Modifier.widthIn(max = SwatchMaxWidth).fillMaxWidth().height(SwatchHeight).semantics { contentDescription = label },
            shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
            color = palette.background,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(DiviShareDimens.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)
            ) {
                Box(modifier = Modifier.size(SwatchDotSize).clip(CircleShape).background(palette.primary))
                Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
                    Box(modifier = Modifier.fillMaxWidth().height(SwatchBarHeight).clip(CircleShape).background(palette.surfaceVariant))
                    Box(modifier = Modifier.fillMaxWidth(SWATCH_SHORT_BAR).height(SwatchBarHeight).clip(CircleShape).background(palette.tertiary))
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private const val SWATCH_SHORT_BAR = 0.6f

@Composable
private fun SettingsRow(
    title: String,
    hint: String,
    onClick: () -> Unit,
    titleColor: Color = Color.Unspecified,
    // For the ones that are turned on and off: the whole row does it, and it is read as a single thing
    checked: Boolean? = null,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (checked == null) Modifier.clickable(onClick = onClick)
                else Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
            )
            .padding(DiviShareDimens.SpacingMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = titleColor)
            Text(text = hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (checked != null) Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        trailing?.invoke()
    }
}
