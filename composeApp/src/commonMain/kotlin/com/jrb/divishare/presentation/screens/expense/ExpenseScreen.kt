package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.RepeatPeriod
import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.platform.rememberImagePicker
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.component.FieldLabel
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.model.label
import com.jrb.divishare.presentation.screens.profile.PhotoSourceSheet
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.dayOf
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.nowMillis
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.category_title
import divishare.composeapp.generated.resources.day_title
import divishare.composeapp.generated.resources.expense_delete_message
import divishare.composeapp.generated.resources.expense_receipt_add
import divishare.composeapp.generated.resources.expense_receipt_change
import divishare.composeapp.generated.resources.expense_receipt_remove
import divishare.composeapp.generated.resources.expense_receipt_rotate
import divishare.composeapp.generated.resources.expense_receipt_sheet_title
import divishare.composeapp.generated.resources.expense_receipt_title
import divishare.composeapp.generated.resources.ic_camera_sheet
import divishare.composeapp.generated.resources.illustration_deleted
import divishare.composeapp.generated.resources.items_edit
import divishare.composeapp.generated.resources.repeat_hint
import divishare.composeapp.generated.resources.repeat_never
import divishare.composeapp.generated.resources.repeat_title
import divishare.composeapp.generated.resources.share_left
import divishare.composeapp.generated.resources.share_mode_by_hand
import divishare.composeapp.generated.resources.share_mode_equal
import divishare.composeapp.generated.resources.share_mode_items
import divishare.composeapp.generated.resources.share_mode_usual
import divishare.composeapp.generated.resources.share_over
import divishare.composeapp.generated.resources.share_title
import kotlin.math.abs
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExpenseScreen(
    groupId: String,
    expenseId: String? = null,
    viewModel: ExpenseViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val picker = rememberImagePicker { viewModel.sendIntent(ExpenseUiIntent.ReceiptPicked(it)) }

    LaunchedEffect(groupId, expenseId) {
        viewModel.sendIntent(ExpenseUiIntent.LoadExpense(groupId, expenseId))
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ExpenseUiEffect.NavigateBack -> onBack()
                // showFeedback suspends until dismissed, so it must not block the collector
                is ExpenseUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ExpenseContent(
            state = state,
            onIntent = {
                // The notice covers the save button: once something is being put right, it is out of the way
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.sendIntent(it)
            }
        )
        FeedbackSnackbarHost(snackbarHostState)
    }

    if (state.showReceiptSheet) {
        PhotoSourceSheet(
            canTakePhoto = picker.canTakePhoto,
            onTakePhoto = {
                viewModel.sendIntent(ExpenseUiIntent.DismissReceiptSheet)
                picker.takePhoto()
            },
            onChooseFromGallery = {
                viewModel.sendIntent(ExpenseUiIntent.DismissReceiptSheet)
                picker.pickFromGallery()
            },
            onDismiss = { viewModel.sendIntent(ExpenseUiIntent.DismissReceiptSheet) },
            title = stringResource(Res.string.expense_receipt_sheet_title)
        )
    }

    state.drafts?.let { ItemsSheet(state = state, drafts = it, onIntent = viewModel::sendIntent) }

    if (state.showDayPicker) {
        DayDialog(
            title = stringResource(Res.string.day_title),
            day = state.day ?: dayOf(nowMillis()),
            onSelect = { viewModel.sendIntent(ExpenseUiIntent.DayChanged(it)) },
            onDismiss = { viewModel.sendIntent(ExpenseUiIntent.DismissDayPicker) }
        )
    }

    if (state.showReceiptViewer) {
        ReceiptViewer(
            model = state.receiptBytes ?: state.receiptUrl,
            isRotating = state.isRotatingReceipt,
            onRotate = { viewModel.sendIntent(ExpenseUiIntent.RotateReceipt) },
            onDismiss = { viewModel.sendIntent(ExpenseUiIntent.DismissReceiptViewer) }
        )
    }

    if (state.showDeleteConfirmation) {
        CustomAlertDialog(
            description = stringResource(Res.string.expense_delete_message),
            illustration = Res.drawable.illustration_deleted,
            onDismiss = { viewModel.sendIntent(ExpenseUiIntent.DismissDelete) },
            onConfirm = { viewModel.sendIntent(ExpenseUiIntent.ConfirmDelete) },
            onCancel = { viewModel.sendIntent(ExpenseUiIntent.DismissDelete) }
        )
    }
}

@Composable
private fun ItemsButton(state: ExpenseUiState, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = DiviShareDimens.ButtonHeight),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius)
    ) {
        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
        Text(
            pluralStringResource(Res.plurals.items_edit, state.items.size, state.items.size)
        )
    }
}

private val ShareMode.label: StringResource
    get() = when (this) {
        ShareMode.EQUAL -> Res.string.share_mode_equal
        ShareMode.USUAL -> Res.string.share_mode_usual
        ShareMode.BY_HAND -> Res.string.share_mode_by_hand
        ShareMode.BY_ITEMS -> Res.string.share_mode_items
    }

private val ScreenMargin = 24.dp
private val FormWidth = 720.dp
private const val AVATAR_PX = 96
private val ParticipantAvatarSize = 32.dp
private val ReceiptThumbSize = 72.dp

// The picture of the ticket: a thumbnail to look at it and the ways to change or remove it, or one button to add it
@Composable
private fun ReceiptSection(state: ExpenseUiState, onIntent: (ExpenseUiIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        FieldLabel(stringResource(Res.string.expense_receipt_title))
        if (state.hasReceipt) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                AsyncImage(
                    model = state.receiptBytes ?: state.receiptUrl,
                    contentDescription = stringResource(Res.string.expense_receipt_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(ReceiptThumbSize)
                        .clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall))
                        .clickable { onIntent(ExpenseUiIntent.ClickReceiptPreview) }
                )
                IconButton(onClick = { onIntent(ExpenseUiIntent.RotateReceipt) }, enabled = !state.isRotatingReceipt) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = stringResource(Res.string.expense_receipt_rotate), tint = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = { onIntent(ExpenseUiIntent.ClickReceipt) }) {
                    Text(stringResource(Res.string.expense_receipt_change))
                }
                TextButton(onClick = { onIntent(ExpenseUiIntent.RemoveReceipt) }) {
                    Text(stringResource(Res.string.expense_receipt_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            OutlinedButton(
                onClick = { onIntent(ExpenseUiIntent.ClickReceipt) },
                modifier = Modifier.fillMaxWidth().heightIn(min = DiviShareDimens.ButtonHeight),
                shape = RoundedCornerShape(DiviShareDimens.CornerRadius)
            ) {
                Icon(painterResource(Res.drawable.ic_camera_sheet), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
                Text(stringResource(Res.string.expense_receipt_add))
            }
        }
    }
}

@Composable
fun ExpenseContent(
    state: ExpenseUiState,
    onIntent: (ExpenseUiIntent) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            val barInset = LocalBottomBarInset.current
            val density = LocalDensity.current
            var buttonsHeight by remember { mutableStateOf(0.dp) }

            // The list goes under the buttons and the bar, and ends above them so the last item can be reached
            LazyColumn(
                modifier = Modifier.widthIn(max = FormWidth).fillMaxSize().padding(horizontal = ScreenMargin),
                contentPadding = PaddingValues(top = 16.dp, bottom = buttonsHeight),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    // A new one starts by its name, with the keyboard ready
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { if (!state.isEditing && state.expenseName.isEmpty()) focus.requestFocus() }
                    ExpenseNameField(
                        modifier = Modifier.focusRequester(focus),
                        value = state.expenseName,
                        onValueChange = { onIntent(ExpenseUiIntent.NameChanged(it)) }
                    )
                }

                item {
                    AmountInputBlock(
                        amount = state.totalAmount,
                        onAmountChange = { onIntent(ExpenseUiIntent.AmountChanged(it)) },
                        currencySymbol = currencySymbol(state.currency),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    DayChoice(
                        day = state.day,
                        onSelect = { onIntent(ExpenseUiIntent.DayChanged(it)) },
                        onOther = { onIntent(ExpenseUiIntent.ClickOtherDay) }
                    )
                }

                item {
                    ChipChoice(
                        bleed = ScreenMargin,
                        options = ExpenseCategory.entries,
                        selected = state.category,
                        onSelect = { onIntent(ExpenseUiIntent.CategoryChanged(it)) },
                        label = { stringResource(it.label) },
                        title = stringResource(Res.string.category_title),
                        icon = { it.icon }
                    )
                }

                item {
                    PayerSection(state = state, onIntent = onIntent)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                        ChipChoice(
                            bleed = ScreenMargin,
                            options = state.shareModes,
                            selected = state.shareMode,
                            onSelect = { onIntent(ExpenseUiIntent.ShareModeChanged(it)) },
                            label = { stringResource(it.label) },
                            title = stringResource(Res.string.share_title)
                        )
                        if (state.shareMode == ShareMode.BY_ITEMS) ItemsButton(state = state, onClick = { onIntent(ExpenseUiIntent.ClickItems) })
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DiviShareDimens.CornerRadius))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall)
                    ) {
                        state.participants.forEachIndexed { index, participant ->
                            ParticipantExpenseRow(
                                name = participant.member.displayName,
                                isSelected = participant.isSelected,
                                isShareEquallyActive = state.shareMode != ShareMode.BY_HAND,
                                canToggle = state.shareMode != ShareMode.BY_ITEMS,
                                avatar = {
                                    val member = participant.member
                                    ProfileAvatar(name = member.displayName, colorKey = member.avatarKey, size = ParticipantAvatarSize, photo = member.avatarUrl?.let { thumbnailUrl(it, AVATAR_PX) })
                                },
                                percentage = participant.percentage,
                                amount = participant.amount,
                                currencySymbol = currencySymbol(state.currency),
                                onToggleSelection = { onIntent(ExpenseUiIntent.ToggleParticipant(participant.member.id)) },
                                onPercentageChange = { onIntent(ExpenseUiIntent.ParticipantPercentageChanged(participant.member.id, it)) },
                                onAmountChange = { onIntent(ExpenseUiIntent.ParticipantAmountChanged(participant.member.id, it)) }
                            )

                            if (index < state.participants.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                    val left = state.leftToShare
                    if (left != 0L) {
                        Text(
                            text = stringResource(if (left > 0) Res.string.share_left else Res.string.share_over, formatMoney(abs(left), state.currency)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (left > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.End,
                            // Read aloud as it changes, without having to go to it
                            modifier = Modifier.fillMaxWidth().padding(top = DiviShareDimens.SpacingSmall).semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }

                if (state.canAttachReceipt) {
                    item { ReceiptSection(state = state, onIntent = onIntent) }
                }

                if (state.canRepeat) {
                    item {
                        val never = stringResource(Res.string.repeat_never)
                        Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
                            ChipChoice(
                                bleed = ScreenMargin,
                                options = listOf<RepeatPeriod?>(null) + RepeatPeriod.entries,
                                selected = state.repeat,
                                onSelect = { onIntent(ExpenseUiIntent.RepeatChanged(it)) },
                                label = { it?.let { period -> stringResource(period.label) } ?: never },
                                title = stringResource(Res.string.repeat_title)
                            )
                            if (state.repeat != null) {
                                Text(
                                    text = stringResource(Res.string.repeat_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Floats over the list, above the bar; the fade keeps the buttons readable over the text behind them
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = FormWidth)
                    .fillMaxWidth()
                    .onSizeChanged { buttonsHeight = with(density) { it.height.toDp() } }
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                        )
                    )
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp + barInset)
            ) {
                ExpenseActionButtons(
                    isSaving = state.isSaving,
                    onConfirm = { onIntent(ExpenseUiIntent.ClickSave) },
                    onDelete = { onIntent(ExpenseUiIntent.ClickDelete) }.takeIf { state.isEditing }
                )
            }
        }
    }
}
