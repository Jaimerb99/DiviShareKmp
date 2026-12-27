package com.jrb.divishare.presentation.screens.settings

import divishare.composeapp.generated.resources.illustration_deleted
import divishare.composeapp.generated.resources.illustration_security
import divishare.composeapp.generated.resources.settings_sync_indicator_hint
import divishare.composeapp.generated.resources.settings_sync_indicator
import divishare.composeapp.generated.resources.settings_continue
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.draw.clip
import com.jrb.divishare.APP_VERSION
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.presentation.theme.paletteOf
import com.jrb.divishare.presentation.theme.themeVariantOf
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.ThemeMode
import com.jrb.divishare.presentation.component.CurrencySelector
import com.jrb.divishare.presentation.component.CustomAlertDialog
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.ic_version
import divishare.composeapp.generated.resources.settings_account
import divishare.composeapp.generated.resources.settings_change_password
import divishare.composeapp.generated.resources.settings_change_password_confirm
import divishare.composeapp.generated.resources.settings_change_password_hint
import divishare.composeapp.generated.resources.settings_currency
import divishare.composeapp.generated.resources.settings_delete_account
import divishare.composeapp.generated.resources.settings_delete_account_action
import divishare.composeapp.generated.resources.settings_delete_account_confirm
import divishare.composeapp.generated.resources.settings_delete_account_hint
import divishare.composeapp.generated.resources.settings_currency_hint
import divishare.composeapp.generated.resources.privacy_policy
import divishare.composeapp.generated.resources.settings_legal
import divishare.composeapp.generated.resources.settings_preferences
import divishare.composeapp.generated.resources.settings_privacy_hint
import divishare.composeapp.generated.resources.settings_terms_hint
import divishare.composeapp.generated.resources.terms_of_use
import divishare.composeapp.generated.resources.settings_previous_names
import divishare.composeapp.generated.resources.settings_previous_names_hint
import divishare.composeapp.generated.resources.settings_theme
import divishare.composeapp.generated.resources.settings_title
import divishare.composeapp.generated.resources.theme_dark
import divishare.composeapp.generated.resources.theme_dracula
import divishare.composeapp.generated.resources.theme_paper
import divishare.composeapp.generated.resources.theme_light
import divishare.composeapp.generated.resources.theme_system
import org.jetbrains.compose.resources.StringResource
import divishare.composeapp.generated.resources.settings_version
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.showFeedback
import kotlinx.coroutines.launch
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
        SettingsContent(state = state, onIntent = viewModel::sendIntent)
        FeedbackSnackbarHost(snackbarHostState)
    }
}

@Composable
private fun SettingsContent(state: SettingsUiState, onIntent: (SettingsUiIntent) -> Unit) {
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
            Text(
                text = stringResource(Res.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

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
                    onClick = { onIntent(SettingsUiIntent.PreviousNamesToggled(!state.settings.showPreviousNames)) }
                ) {
                    Switch(
                        checked = state.settings.showPreviousNames,
                        onCheckedChange = { onIntent(SettingsUiIntent.PreviousNamesToggled(it)) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    title = stringResource(Res.string.settings_sync_indicator),
                    hint = stringResource(Res.string.settings_sync_indicator_hint),
                    onClick = { onIntent(SettingsUiIntent.SyncIndicatorToggled(!state.settings.showSyncIndicator)) }
                ) {
                    Switch(
                        checked = state.settings.showSyncIndicator,
                        onCheckedChange = { onIntent(SettingsUiIntent.SyncIndicatorToggled(it)) }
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

private val SwatchWidth = 72.dp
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
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            listOf(ThemeMode.SYSTEM, opposite, ThemeMode.DRACULA, ThemeMode.PAPER).forEach { mode ->
                ThemeSwatch(
                    label = stringResource(mode.label()),
                    palette = paletteOf(themeVariantOf(mode, systemIsDark)),
                    selected = mode == shown,
                    onClick = { onSelect(mode) }
                )
            }
        }
    }
}

// A miniature of the theme: its background with the accent and two surfaces, pressable
@Composable
private fun ThemeSwatch(label: String, palette: ColorScheme, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(width = SwatchWidth, height = SwatchHeight),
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
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(DiviShareDimens.SpacingMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = titleColor)
            Text(text = hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}
