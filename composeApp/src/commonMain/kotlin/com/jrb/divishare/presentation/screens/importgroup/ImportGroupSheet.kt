package com.jrb.divishare.presentation.screens.importgroup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.SplitwiseImport
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.platform.rememberFilePicker
import com.jrb.divishare.presentation.component.ChoiceChip
import com.jrb.divishare.presentation.component.CloseKeyboardOnBack
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.IllustrationImage
import com.jrb.divishare.presentation.component.Labeled
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.SheetTitle
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.sheetImePadding
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatMoney
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.illustration_friends
import divishare.composeapp.generated.resources.import_choose
import divishare.composeapp.generated.resources.import_done
import divishare.composeapp.generated.resources.import_expenses
import divishare.composeapp.generated.resources.import_not_listed
import divishare.composeapp.generated.resources.import_payments
import divishare.composeapp.generated.resources.import_skipped
import divishare.composeapp.generated.resources.import_split_note
import divishare.composeapp.generated.resources.import_steps
import divishare.composeapp.generated.resources.import_summary
import divishare.composeapp.generated.resources.import_title
import divishare.composeapp.generated.resources.import_who
import divishare.composeapp.generated.resources.project_title_placeholder
import divishare.composeapp.generated.resources.title_label
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Brings a group from Splitwise with the file it exports. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportGroupSheet(onDismiss: () -> Unit, onImported: (String) -> Unit, viewModel: ImportGroupViewModel = koinViewModel()) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val chooseFile = rememberFilePicker { viewModel.sendIntent(ImportGroupUiIntent.FilePicked(it)) }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ImportGroupUiEffect.Imported -> onImported(effect.groupId)
                is ImportGroupUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
            }
        }
    }
    DisposableEffect(Unit) { onDispose { viewModel.sendIntent(ImportGroupUiIntent.Reset) } }

    BrowserBackCloses(onDismiss)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        CloseKeyboardOnBack()
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sheetImePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DiviShareDimens.ScreenPadding)
                    .padding(bottom = DiviShareDimens.SpacingExtraLarge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
            ) {
                SheetTitle(stringResource(Res.string.import_title))
                val found = state.found
                if (found == null) {
                    IllustrationImage(Res.drawable.illustration_friends)
                    Text(stringResource(Res.string.import_steps), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    TextButtonBox(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(Res.string.import_choose),
                        onClick = chooseFile
                    )
                } else {
                    Found(found, state, viewModel::sendIntent)
                }
            }
            FeedbackSnackbarHost(snackbarHostState)
        }
    }
}

@Composable
private fun Found(found: SplitwiseImport, state: ImportGroupUiState, onIntent: (ImportGroupUiIntent) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Labeled(label = stringResource(Res.string.title_label)) {
        NameTextField(
            value = state.name,
            onValueChange = { onIntent(ImportGroupUiIntent.NameChanged(it)) },
            placeholder = stringResource(Res.string.project_title_placeholder)
        )
    }
    Column(
        modifier = Modifier.fillMaxWidth().background(scheme.primaryContainer, MaterialTheme.shapes.medium).padding(DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        found.ledgers.forEach { ledger ->
            val expenses = pluralStringResource(Res.plurals.import_expenses, ledger.expenses.size, ledger.expenses.size)
            val payments = pluralStringResource(Res.plurals.import_payments, ledger.payments.size, ledger.payments.size)
            Text(
                text = stringResource(Res.string.import_summary, if (ledger.payments.isEmpty()) expenses else "$expenses, $payments", formatMoney(ledger.totalCents, ledger.currency)),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onPrimaryContainer
            )
        }
        val note = if (found.ledgers.size > 1) stringResource(Res.string.import_split_note) else null
        val skipped = if (found.skipped > 0) pluralStringResource(Res.plurals.import_skipped, found.skipped, found.skipped) else null
        listOfNotNull(note, skipped).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onPrimaryContainer) }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(stringResource(Res.string.import_who), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            found.people.forEachIndexed { index, person ->
                ChoiceChip(person, selected = state.me == index, onClick = { onIntent(ImportGroupUiIntent.MeChanged(index)) })
            }
            ChoiceChip(stringResource(Res.string.import_not_listed), selected = state.me == NOT_LISTED, onClick = { onIntent(ImportGroupUiIntent.MeChanged(NOT_LISTED)) })
        }
    }
    TextButtonBox(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.import_done),
        enabled = state.canImport,
        onClick = { onIntent(ImportGroupUiIntent.ClickImport) }
    )
}
