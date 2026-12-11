package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.component.DestructiveButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.presentation.component.AddFromContactsSheet
import com.jrb.divishare.presentation.component.AddManualParticipantSheet
import com.jrb.divishare.presentation.component.AddMemberOptionsSheet
import com.jrb.divishare.presentation.component.CustomAlertDialog
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.rememberContactsPermissionRequester
import com.jrb.divishare.presentation.component.ExpenseActionItem
import com.jrb.divishare.presentation.component.ExpenseItem
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.ProjectBadge
import com.jrb.divishare.presentation.component.approximateAmountText
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.illustration_deleted
import divishare.composeapp.generated.resources.remove_member_confirm
import divishare.composeapp.generated.resources.remove_member_message
import divishare.composeapp.generated.resources.remove_member
import androidx.compose.material.icons.filled.PersonRemove
import com.jrb.divishare.utils.formatCents
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_open
import divishare.composeapp.generated.resources.create_new
import divishare.composeapp.generated.resources.leave_group
import divishare.composeapp.generated.resources.leave_group_last_message
import divishare.composeapp.generated.resources.leave_group_message
import divishare.composeapp.generated.resources.project_total_spent
import divishare.composeapp.generated.resources.section_balance
import divishare.composeapp.generated.resources.section_expenses
import divishare.composeapp.generated.resources.settlement_confirm_paid
import divishare.composeapp.generated.resources.settlement_confirm_waived
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ContentMaxWidth = DiviShareDimens.FormMaxWidth * 2
private val CompactActionsWidth = 360.dp

@Composable
fun ProjectScreen(
    projectId: String,
    viewModel: ProjectViewModel = koinViewModel(),
    onNavigateToNewExpense: (String) -> Unit,
    onNavigateToExpenseDetail: (String) -> Unit,
    onNavigateToActivity: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val requestContactsPermission = rememberContactsPermissionRequester { granted ->
        viewModel.sendIntent(ProjectUiIntent.ContactsPermissionResult(granted))
    }

    LaunchedEffect(projectId) {
        viewModel.sendIntent(ProjectUiIntent.LoadProject(projectId))
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is ProjectUiEffect.NavigateBack -> onNavigateBack()
                is ProjectUiEffect.NavigateToNewExpense -> onNavigateToNewExpense(effect.groupId)
                is ProjectUiEffect.NavigateToActivity -> onNavigateToActivity(effect.groupId)
                is ProjectUiEffect.NavigateToExpenseDetail -> onNavigateToExpenseDetail(effect.expenseId)
                is ProjectUiEffect.RequestContactsPermission -> requestContactsPermission()
                // showFeedback suspends until dismissed, so it must not block the collector
                is ProjectUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
                is ProjectUiEffect.ShowSuccess -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.SUCCESS) }
                is ProjectUiEffect.ShowInfo -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.INFO) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val group = state.group
        if (state.isLoading || group == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            ProjectContent(state = state, group = group, onIntent = viewModel::sendIntent)
        }
        FeedbackSnackbarHost(snackbarHostState)
    }

    ProjectDialogs(state = state, onIntent = viewModel::sendIntent)
}

@Composable
private fun ProjectContent(
    state: ProjectUiState,
    group: Group,
    onIntent: (ProjectUiIntent) -> Unit
) {
    val membersById = group.members.associateBy { it.id }

    LazyColumn(
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
        contentPadding = PaddingValues(
            start = DiviShareDimens.ScreenPadding,
            top = DiviShareDimens.SpacingSmall,
            end = DiviShareDimens.ScreenPadding,
            bottom = DiviShareDimens.SpacingMedium + LocalBottomBarInset.current
        ),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall, Alignment.CenterHorizontally)
            ) {
                Box(modifier = Modifier.weight(1f, fill = false)) { ProjectBadge(title = group.name) }
                BalanceStatusChip(state.shownBalanceStatus, onClick = { onIntent(ProjectUiIntent.ClickBalanceStatus) })
            }
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Text(
                text = stringResource(Res.string.project_total_spent, "${state.totalSpentCents.formatCents()} ${group.currency}"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            MembersSection(
                members = group.members,
                showPreviousNames = state.showPreviousNames,
                selectedMemberId = state.selectedMemberId,
                shakeTrigger = state.memberShakeTrigger,
                canRemoveMembers = state.canRemoveMembers,
                currentUserId = state.currentUserId,
                onInvite = { onIntent(ProjectUiIntent.ClickInvite) },
                onAddMember = { onIntent(ProjectUiIntent.ClickAddMember) },
                onMemberClick = { onIntent(ProjectUiIntent.ClickMember(it)) },
                onRemoveMember = { onIntent(ProjectUiIntent.ClickRemoveMember) }
            )
        }

        item { SectionHeader(stringResource(Res.string.section_expenses)) }
        items(state.expenses.filter { !it.isArchived }, key = { it.id }) { expense ->
            ExpenseItem(
                expenseName = expense.description,
                onClick = { onIntent(ProjectUiIntent.ClickExpense(expense.id)) },
                syncState = expense.syncState
            )
        }
        item {
            ExpenseActionItem(
                title = stringResource(Res.string.create_new),
                onClick = { onIntent(ProjectUiIntent.ClickCreateExpense) }
            )
        }

        item {
            SectionHeader(stringResource(Res.string.section_balance))
        }
        if (state.transfers.isEmpty()) {
            item { AllSettledMessage() }
        } else {
            items(state.transfers, key = { "${it.fromMemberId}-${it.toMemberId}" }) { transfer ->
                DebtRow(
                    transfer = transfer,
                    from = membersById[transfer.fromMemberId],
                    to = membersById[transfer.toMemberId],
                    currency = group.currency,
                    approximate = approximateAmountText(transfer.amountCents, group.currency, state.preferredCurrency, state.rates),
                    onClick = { onIntent(ProjectUiIntent.ClickTransfer(transfer)) }
                )
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compact = maxWidth < CompactActionsWidth
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
                ) {
                FilledTonalButton(
                    onClick = { onIntent(ProjectUiIntent.ClickActivity) },
                    modifier = Modifier.weight(1f).height(DiviShareDimens.ButtonHeight),
                    shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
                    contentPadding = PaddingValues(horizontal = DiviShareDimens.SpacingSmall)
                ) {
                    if (!compact) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(DiviShareDimens.SpacingSmall))
                    }
                    Text(
                        text = stringResource(Res.string.activity_open),
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DestructiveButton(
                    text = stringResource(Res.string.leave_group),
                    onClick = { onIntent(ProjectUiIntent.ClickLeave) },
                    modifier = Modifier.weight(1f)
                )
                }
            }
        }
    }
}

@Composable
private fun ProjectDialogs(
    state: ProjectUiState,
    onIntent: (ProjectUiIntent) -> Unit
) {
    val group = state.group

    // Looked up again so the sheet follows the debt while it changes, and goes away once it no longer exists
    val selected = state.selectedTransfer?.let { open ->
        state.transfers.firstOrNull { it.fromMemberId == open.fromMemberId && it.toMemberId == open.toMemberId }
    }
    if (selected != null && group != null) {
        val members = group.members.associateBy { it.id }
        DebtDetailSheet(
            transfer = selected,
            from = members[selected.fromMemberId],
            to = members[selected.toMemberId],
            expenses = state.expenses,
            balances = state.balances,
            currency = group.currency,
            approximate = approximateAmountText(selected.amountCents, group.currency, state.preferredCurrency, state.rates),
            canMarkPaid = group.canMarkPaid(selected, state.currentUserId),
            canWaive = group.canWaive(selected, state.currentUserId),
            onMarkPaid = { onIntent(ProjectUiIntent.ClickSettle(selected, SettlementKind.PAID)) },
            onWaive = { onIntent(ProjectUiIntent.ClickSettle(selected, SettlementKind.WAIVED)) },
            onDismiss = { onIntent(ProjectUiIntent.DismissTransfer) }
        )
    }

    state.pendingSettlement?.let { pending ->
        val members = group?.members.orEmpty().associateBy { it.id }
        val args = arrayOf(
            members[pending.transfer.fromMemberId]?.displayName.orEmpty(),
            "${pending.transfer.amountCents.formatCents()} ${group?.currency.orEmpty()}",
            members[pending.transfer.toMemberId]?.displayName.orEmpty()
        )
        val message = when (pending.kind) {
            SettlementKind.PAID -> stringResource(Res.string.settlement_confirm_paid, *args)
            SettlementKind.WAIVED -> stringResource(Res.string.settlement_confirm_waived, *args)
        }
        CustomAlertDialog(
            description = message,
            onDismiss = { onIntent(ProjectUiIntent.DismissSettlement) },
            onConfirm = { onIntent(ProjectUiIntent.ConfirmSettlement) },
            onCancel = { onIntent(ProjectUiIntent.DismissSettlement) }
        )
    }

    if (state.showAddMemberOptions) {
        AddMemberOptionsSheet(
            onAddByName = { onIntent(ProjectUiIntent.ClickAddManually) },
            onAddFromContacts = { onIntent(ProjectUiIntent.ClickAddFromContacts) },
            onDismiss = { onIntent(ProjectUiIntent.DismissAddMember) }
        )
    }

    if (state.showManualAddSheet) {
        AddManualParticipantSheet(
            manualName = state.manualName,
            isNameInvalid = state.isManualNameInvalid,
            onNameChange = { onIntent(ProjectUiIntent.ManualNameChanged(it)) },
            email = state.manualEmail,
            emailSearch = state.emailSearch,
            onEmailChange = { onIntent(ProjectUiIntent.ManualEmailChanged(it)) },
            onSearchEmail = { onIntent(ProjectUiIntent.SearchByEmail) },
            onAddClick = { onIntent(ProjectUiIntent.SubmitManualAdd) },
            onDismiss = { onIntent(ProjectUiIntent.DismissAddMember) }
        )
    }

    if (state.showContactsSheet) {
        AddFromContactsSheet(
            status = state.contactsStatus,
            error = state.contactsError,
            skippedLocalNumbers = state.skippedLocalNumbers,
            searchQuery = state.searchQuery,
            onSearchQueryChange = { onIntent(ProjectUiIntent.SearchQueryChanged(it)) },
            onSearchContactsClick = { onIntent(ProjectUiIntent.ClickSyncContacts) },
            availableContacts = state.availableContacts,
            onContactToggle = { onIntent(ProjectUiIntent.AddContact(it)) },
            onAddManually = {
                onIntent(ProjectUiIntent.DismissAddMember)
                onIntent(ProjectUiIntent.ClickAddManually)
            },
            onDismiss = { onIntent(ProjectUiIntent.DismissAddMember) }
        )
    }

    if (state.showInvitation) {
        InvitationDialog(
            state = state,
            onUsesChanged = { onIntent(ProjectUiIntent.InvitationUsesChanged(it)) },
            onGenerate = { onIntent(ProjectUiIntent.CreateInvitation) },
            onDismiss = { onIntent(ProjectUiIntent.DismissInvitation) }
        )
    }

    if (state.showRemoveMemberConfirmation) {
        CustomAlertDialog(
            title = stringResource(Res.string.remove_member),
            description = stringResource(Res.string.remove_member_message, state.selectedMember?.displayName.orEmpty()),
            icon = Icons.Default.PersonRemove,
            illustration = Res.drawable.illustration_deleted,
            confirmText = stringResource(Res.string.remove_member_confirm),
            destructive = true,
            onDismiss = { onIntent(ProjectUiIntent.DismissRemoveMember) },
            onConfirm = { onIntent(ProjectUiIntent.ConfirmRemoveMember) },
            onCancel = { onIntent(ProjectUiIntent.DismissRemoveMember) }
        )
    }

    if (state.showLeaveConfirmation) {
        CustomAlertDialog(
            title = stringResource(Res.string.leave_group),
            description = stringResource(
                if (state.isLastRegisteredMember) Res.string.leave_group_last_message else Res.string.leave_group_message
            ),
            onDismiss = { onIntent(ProjectUiIntent.DismissLeave) },
            onConfirm = { onIntent(ProjectUiIntent.ConfirmLeave) },
            onCancel = { onIntent(ProjectUiIntent.DismissLeave) }
        )
    }
}
