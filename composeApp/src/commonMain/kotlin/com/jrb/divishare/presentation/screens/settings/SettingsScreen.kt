package com.jrb.divishare.presentation.screens.settings

import divishare.composeapp.generated.resources.settings_sync_indicator_hint
import divishare.composeapp.generated.resources.settings_sync_indicator
import divishare.composeapp.generated.resources.settings_continue
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.component.CurrencyChip
import com.jrb.divishare.presentation.component.CurrencyPickerSheet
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
import divishare.composeapp.generated.resources.settings_currency_hint
import divishare.composeapp.generated.resources.settings_preferences
import divishare.composeapp.generated.resources.settings_previous_names
import divishare.composeapp.generated.resources.settings_previous_names_hint
import divishare.composeapp.generated.resources.settings_title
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
private const val APP_VERSION = "1.0"

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    onNavigateToChangePassword: (email: String) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is SettingsUiEffect.NavigateToChangePassword -> onNavigateToChangePassword(effect.email)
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
                    CurrencyChip(currency = state.settings.defaultCurrency, onClick = { onIntent(SettingsUiIntent.ClickCurrency) })
                }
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

    if (state.showCurrencyPicker) {
        CurrencyPickerSheet(
            currencies = state.currencies,
            selected = state.settings.defaultCurrency,
            onSelect = { onIntent(SettingsUiIntent.CurrencySelected(it)) },
            onDismiss = { onIntent(SettingsUiIntent.DismissCurrencyPicker) }
        )
    }

    if (state.showPasswordConfirmation) {
        CustomAlertDialog(
            title = stringResource(Res.string.settings_change_password),
            icon = Icons.Default.Lock,
            confirmText = stringResource(Res.string.settings_continue),
            description = stringResource(Res.string.settings_change_password_confirm),
            onDismiss = { onIntent(SettingsUiIntent.DismissPasswordConfirmation) },
            onConfirm = { onIntent(SettingsUiIntent.ConfirmChangePassword) },
            onCancel = { onIntent(SettingsUiIntent.DismissPasswordConfirmation) }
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

@Composable
private fun SettingsRow(
    title: String,
    hint: String,
    onClick: () -> Unit,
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
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(text = hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}
