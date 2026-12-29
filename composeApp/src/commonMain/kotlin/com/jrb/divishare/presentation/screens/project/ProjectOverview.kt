package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.shownCategory
import com.jrb.divishare.platform.BrowserBackCloses
import com.jrb.divishare.presentation.common.asString
import com.jrb.divishare.presentation.component.ApproximateAmount
import com.jrb.divishare.presentation.component.BigAmount
import com.jrb.divishare.presentation.component.ButtonShape
import com.jrb.divishare.presentation.component.CloseKeyboardOnBack
import com.jrb.divishare.presentation.component.GroupIconButton
import com.jrb.divishare.presentation.component.IconPickerDialog
import com.jrb.divishare.presentation.component.NameTextField
import com.jrb.divishare.presentation.component.NumberField
import com.jrb.divishare.presentation.component.PaymentReviewRow
import com.jrb.divishare.presentation.component.SheetTitle
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.sheetImePadding
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.asWrittenHere
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.formatPercentage
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.deleted_empty
import divishare.composeapp.generated.resources.deleted_title
import divishare.composeapp.generated.resources.export_open
import divishare.composeapp.generated.resources.leave_group
import divishare.composeapp.generated.resources.more_archive
import divishare.composeapp.generated.resources.more_archive_hint
import divishare.composeapp.generated.resources.more_deleted
import divishare.composeapp.generated.resources.more_deleted_hint
import divishare.composeapp.generated.resources.more_edit
import divishare.composeapp.generated.resources.more_edit_hint
import divishare.composeapp.generated.resources.more_export_hint
import divishare.composeapp.generated.resources.more_unarchive
import divishare.composeapp.generated.resources.more_usual_split
import divishare.composeapp.generated.resources.more_usual_split_hint
import divishare.composeapp.generated.resources.restore
import divishare.composeapp.generated.resources.save_split
import divishare.composeapp.generated.resources.title_label
import divishare.composeapp.generated.resources.total_spent_label
import divishare.composeapp.generated.resources.usual_split_hint
import divishare.composeapp.generated.resources.usual_split_part
import divishare.composeapp.generated.resources.usual_split_reset
import divishare.composeapp.generated.resources.you_are_even
import divishare.composeapp.generated.resources.you_are_owed
import divishare.composeapp.generated.resources.you_owe
import divishare.composeapp.generated.resources.your_share_label
import org.jetbrains.compose.resources.stringResource

/** The first thing to be seen in a group: what this person owes or is owed, and what everything has cost. */
@Composable
fun GroupSummaryCard(state: ProjectUiState, currency: String, approximate: String?, onStatusClick: () -> Unit) {
    val own = state.ownBalanceCents
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(modifier = Modifier.padding(DiviShareDimens.SpacingMedium), verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            if (state.ownMemberId != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(if (own > 0) Res.string.you_are_owed else if (own < 0) Res.string.you_owe else Res.string.you_are_even),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    BalanceStatusChip(state.shownBalanceStatus, onClick = onStatusClick)
                }
                if (own != 0L) {
                    Column {
                        BigAmount(formatMoney(if (own < 0) -own else own, currency), MaterialTheme.typography.headlineLarge, if (own > 0) DiviShareTheme.colors.positiveBalance else DiviShareTheme.colors.negativeBalance)
                        approximate?.let { ApproximateAmount(it) }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SmallFigure(stringResource(Res.string.total_spent_label), formatMoney(state.totalSpentCents, currency))
                if (state.ownMemberId != null) SmallFigure(stringResource(Res.string.your_share_label), formatMoney(state.ownShareCents, currency))
            }
        }
    }
}

@Composable
private fun SmallFigure(label: String, value: String) {
    Column(modifier = Modifier.padding(end = DiviShareDimens.SpacingMedium)) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** An icon with its name under it: several fit in a row, also with large letters. */
@Composable
fun ToolButton(icon: ImageVector, text: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = DiviShareDimens.ButtonHeight),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        contentPadding = PaddingValues(horizontal = DiviShareDimens.SpacingExtraSmall, vertical = DiviShareDimens.SpacingSmall)
    ) {
        val style = if (LocalDensity.current.fontScale > 1.3f) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = text,
                style = style,
                fontWeight = FontWeight.Bold, maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize)
            )
        }
    }
}

/** What is not needed every day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreSheet(group: Group, canExport: Boolean, canRecover: Boolean, reviewsPayments: Boolean?, onExport: () -> Unit, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissMore) }
    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = DiviShareDimens.SpacingLarge)) {
            Box(modifier = Modifier.padding(horizontal = DiviShareDimens.ScreenPadding, vertical = DiviShareDimens.SpacingSmall)) { SheetTitle(group.name) }
            MoreRow(Icons.Default.Edit, stringResource(Res.string.more_edit), stringResource(Res.string.more_edit_hint)) { onIntent(ProjectUiIntent.ClickEdit) }
            MoreRow(Icons.Default.Balance, stringResource(Res.string.more_usual_split), stringResource(Res.string.more_usual_split_hint)) { onIntent(ProjectUiIntent.ClickUsualSplit) }
            if (reviewsPayments != null) PaymentReviewRow(reviewsPayments, Modifier.padding(horizontal = DiviShareDimens.ScreenPadding)) { onIntent(ProjectUiIntent.SetReviewsPayments(it)) }
            if (canExport) MoreRow(Icons.Default.FileDownload, stringResource(Res.string.export_open), stringResource(Res.string.more_export_hint), onClick = onExport)
            if (canRecover) MoreRow(Icons.Default.RestoreFromTrash, stringResource(Res.string.more_deleted), stringResource(Res.string.more_deleted_hint)) { onIntent(ProjectUiIntent.ClickDeleted) }
            if (group.isArchived) MoreRow(Icons.Default.Unarchive, stringResource(Res.string.more_unarchive)) { onIntent(ProjectUiIntent.ToggleArchived) }
            else MoreRow(Icons.Default.Archive, stringResource(Res.string.more_archive), stringResource(Res.string.more_archive_hint)) { onIntent(ProjectUiIntent.ToggleArchived) }
            MoreRow(Icons.AutoMirrored.Filled.Logout, stringResource(Res.string.leave_group), isDestructive = true) { onIntent(ProjectUiIntent.ClickLeave) }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, hint: String? = null, isDestructive: Boolean = false, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent, contentColor = if (isDestructive) scheme.error else scheme.onSurface) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = DiviShareDimens.ScreenPadding, vertical = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            Icon(icon, contentDescription = null, tint = if (isDestructive) scheme.error else scheme.primary, modifier = Modifier.size(24.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
            }
        }
    }
}

/** The name and the icon of the group. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGroupSheet(edited: GroupLook, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissEdit) }
    var isChoosingIcon by remember { mutableStateOf(false) }
    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        CloseKeyboardOnBack()
        Column(
            modifier = Modifier.fillMaxWidth().sheetImePadding().verticalScroll(rememberScrollState())
                .padding(start = DiviShareDimens.ScreenPadding, end = DiviShareDimens.ScreenPadding, bottom = DiviShareDimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            SheetTitle(stringResource(Res.string.more_edit))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                GroupIconButton(icon = edited.icon, onClick = { isChoosingIcon = true })
                NameTextField(
                    value = edited.name,
                    onValueChange = { onIntent(ProjectUiIntent.EditChanged(edited.copy(name = it))) },
                    placeholder = stringResource(Res.string.title_label),
                    modifier = Modifier.weight(1f)
                )
            }
            TextButtonBox(
                text = stringResource(Res.string.save_split),
                enabled = edited.name.isNotBlank(),
                onClick = { onIntent(ProjectUiIntent.SaveEdit) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (isChoosingIcon) {
        IconPickerDialog(
            selectedIconKey = edited.icon,
            onIconSelected = {
                isChoosingIcon = false
                onIntent(ProjectUiIntent.EditChanged(edited.copy(icon = it)))
            },
            onDismiss = { isChoosingIcon = false }
        )
    }
}

/** The part of each one, and what it means in a hundred. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsualSplitSheet(group: Group, drafts: Map<String, String>, weights: Map<String, Double>?, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissUsualSplit) }
    val sum = weights?.values?.sum()
    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        CloseKeyboardOnBack()
        Column(
            modifier = Modifier.fillMaxWidth().sheetImePadding().verticalScroll(rememberScrollState())
                .padding(start = DiviShareDimens.ScreenPadding, end = DiviShareDimens.ScreenPadding, bottom = DiviShareDimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            SheetTitle(stringResource(Res.string.more_usual_split))
            Text(stringResource(Res.string.usual_split_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            group.members.filter { it.id in drafts }.forEach { member ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
                    Text(member.displayName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Surface(shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall), color = MaterialTheme.colorScheme.primaryContainer) {
                        NumberField(
                            value = drafts.getValue(member.id),
                            onValueChange = { onIntent(ProjectUiIntent.WeightChanged(member.id, it)) },
                            textStyle = MaterialTheme.typography.titleMedium,
                            name = stringResource(Res.string.usual_split_part, member.displayName),
                            modifier = Modifier.padding(DiviShareDimens.SpacingExtraSmall).width(72.dp).heightIn(min = 40.dp)
                        )
                    }
                    Text(
                        text = if (sum == null) "" else "${formatPercentage((weights[member.id] ?: 0.0) * 100 / sum).asWrittenHere()} %",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(64.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                OutlinedButton(shape = ButtonShape, onClick = { onIntent(ProjectUiIntent.ResetWeights) }, modifier = Modifier.weight(1f).heightIn(min = DiviShareDimens.ButtonHeight)) { Text(stringResource(Res.string.usual_split_reset), fontWeight = FontWeight.Bold) }
                Button(shape = ButtonShape, onClick = { onIntent(ProjectUiIntent.SaveWeights) }, enabled = weights != null, modifier = Modifier.weight(1f).heightIn(min = DiviShareDimens.ButtonHeight)) { Text(stringResource(Res.string.save_split), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeletedSheet(deleted: Asked<List<Expense>>, currency: String, restoringId: String?, onIntent: (ProjectUiIntent) -> Unit) {
    val close = { onIntent(ProjectUiIntent.DismissDeleted) }
    BrowserBackCloses(close)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = DiviShareDimens.ScreenPadding, end = DiviShareDimens.ScreenPadding, bottom = DiviShareDimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
        ) {
            SheetTitle(stringResource(Res.string.deleted_title))
            when {
                deleted.error != null -> Text(deleted.error.asString(), color = MaterialTheme.colorScheme.error)
                deleted.value == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                deleted.value.isEmpty() -> Text(stringResource(Res.string.deleted_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> deleted.value.forEach { expense ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                        Icon(expense.shownCategory.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(expense.description, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${formatMoney(expense.amountCents, currency)} · ${formatMillisDateOnly(expense.createdAt, withYear = false)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onIntent(ProjectUiIntent.RestoreExpense(expense)) }, enabled = restoringId == null) { Text(stringResource(Res.string.restore)) }
                    }
                }
            }
        }
    }
}
