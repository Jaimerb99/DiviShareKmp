package com.jrb.divishare.presentation.screens.expense

import divishare.composeapp.generated.resources.expense_receipt_close
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import divishare.composeapp.generated.resources.illustration_deleted
import org.jetbrains.compose.resources.painterResource
import divishare.composeapp.generated.resources.expense_receipt_sheet_title
import divishare.composeapp.generated.resources.expense_receipt_remove
import divishare.composeapp.generated.resources.expense_receipt_change
import divishare.composeapp.generated.resources.expense_receipt_add
import divishare.composeapp.generated.resources.expense_receipt_title
import divishare.composeapp.generated.resources.ic_camera_sheet
import com.jrb.divishare.presentation.screens.profile.PhotoSourceSheet
import com.jrb.divishare.platform.rememberImagePicker
import coil3.compose.AsyncImage
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.presentation.component.*
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.expense_delete_message
import divishare.composeapp.generated.resources.expense_paid_by
import kotlinx.coroutines.launch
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
            onIntent = { viewModel.sendIntent(it) }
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

    if (state.showReceiptViewer) {
        ReceiptViewer(
            model = state.receiptBytes ?: state.receiptUrl,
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
private fun PayerSelector(
    state: ExpenseUiState,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(
            text = stringResource(Res.string.expense_paid_by),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            items(state.participants, key = { it.member.id }) { participant ->
                FilterChip(
                    selected = participant.member.id == state.payerId,
                    // The payer cannot change once the expense exists
                    enabled = !state.isEditing,
                    onClick = { onSelect(participant.member.id) },
                    label = { Text(participant.member.displayName) }
                )
            }
        }
    }
}

private val ReceiptThumbSize = 72.dp

// The picture of the ticket: a thumbnail to look at it and the ways to change or remove it, or one button to add it
@Composable
private fun ReceiptSection(state: ExpenseUiState, onIntent: (ExpenseUiIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(
            text = stringResource(Res.string.expense_receipt_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.hasReceipt) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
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
                modifier = Modifier.fillMaxWidth().height(DiviShareDimens.ButtonHeight),
                shape = RoundedCornerShape(DiviShareDimens.CornerRadius)
            ) {
                Icon(painterResource(Res.drawable.ic_camera_sheet), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
                Text(stringResource(Res.string.expense_receipt_add))
            }
        }
    }
}

private const val MAX_ZOOM = 6f
private const val DOUBLE_TAP_ZOOM = 3f

// The whole picture over the screen, to look at it closely: pinch or double tap to zoom, drag to move around it
@Composable
private fun ReceiptViewer(model: Any?, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }

    // The picture cannot be dragged further than its own edges
    fun limited(candidate: Offset, zoom: Float): Offset {
        val maxX = box.width * (zoom - 1f) / 2f
        val maxY = box.height * (zoom - 1f) / 2f
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .onSizeChanged { box = it }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = if (scale > 1f) 1f else DOUBLE_TAP_ZOOM
                        offset = Offset.Zero
                    })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
                        offset = limited(offset + pan * scale, scale)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(Res.string.expense_receipt_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(DiviShareDimens.SpacingSmall)
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(DiviShareDimens.SpacingSmall)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.expense_receipt_close),
                    tint = Color.White
                )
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
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = buttonsHeight + barInset),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ExpenseNameField(
                        value = state.expenseName,
                        onValueChange = { onIntent(ExpenseUiIntent.NameChanged(it)) }
                    )
                }

                item {
                    PayerSelector(state = state, onSelect = { onIntent(ExpenseUiIntent.PayerChanged(it)) })
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AmountInputBlock(
                            amount = state.totalAmount,
                            onAmountChange = { onIntent(ExpenseUiIntent.AmountChanged(it)) },
                            currencySymbol = currencySymbol(state.currency),
                            modifier = Modifier.weight(1f)
                        )
                        ShareEquallyButton(
                            isActive = state.isShareEqually,
                            onClick = { onIntent(ExpenseUiIntent.ToggleShareEqually) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (state.canAttachReceipt) {
                    item { ReceiptSection(state = state, onIntent = onIntent) }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            .padding(16.dp)
                    ) {
                        state.participants.forEachIndexed { index, participant ->
                            ParticipantExpenseRow(
                                name = participant.member.displayName,
                                isSelected = participant.isSelected,
                                isShareEquallyActive = state.isShareEqually,
                                percentage = participant.percentage,
                                amount = participant.amount,
                                currencySymbol = currencySymbol(state.currency),
                                onToggleSelection = { onIntent(ExpenseUiIntent.ToggleParticipant(participant.member.id)) },
                                onPercentageChange = { onIntent(ExpenseUiIntent.ParticipantPercentageChanged(participant.member.id, it)) },
                                onAmountChange = { onIntent(ExpenseUiIntent.ParticipantAmountChanged(participant.member.id, it)) }
                            )

                            if (index < state.participants.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))
                            }
                        }
                    }
                }
            }

            // Floats over the list, above the bar; the fade keeps the buttons readable over the text behind them
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = barInset)
                    .onSizeChanged { buttonsHeight = with(density) { it.height.toDp() } }
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
                        )
                    )
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp)
            ) {
                ExpenseActionButtons(
                    onConfirm = { onIntent(ExpenseUiIntent.ClickSave) },
                    onCancel = { onIntent(ExpenseUiIntent.ClickCancel) },
                    onDelete = { onIntent(ExpenseUiIntent.ClickDelete) }
                )
            }
        }
    }
}
