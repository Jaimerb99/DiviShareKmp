package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PieChart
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.platform.ExportedFile
import com.jrb.divishare.platform.deviceLanguageTag
import com.jrb.divishare.platform.rememberFileSaver
import com.jrb.divishare.platform.rememberTextSharer
import com.jrb.divishare.presentation.component.AddButton
import com.jrb.divishare.presentation.component.AddButtonRoom
import com.jrb.divishare.presentation.component.AddFromContactsSheet
import com.jrb.divishare.presentation.component.AddManualParticipantSheet
import com.jrb.divishare.presentation.component.AddMemberOptionsSheet
import com.jrb.divishare.presentation.component.CustomAlertDialog
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.approximateAmountText
import com.jrb.divishare.presentation.component.rememberContactsPermissionRequester
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.model.icon
import com.jrb.divishare.presentation.model.label
import com.jrb.divishare.presentation.screens.expense.ReceiptViewer
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.CsvLabels
import com.jrb.divishare.utils.fileNameOf
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.groupCsv
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.add_expense
import divishare.composeapp.generated.resources.csv_amount
import divishare.composeapp.generated.resources.csv_category
import divishare.composeapp.generated.resources.csv_date
import divishare.composeapp.generated.resources.csv_expense
import divishare.composeapp.generated.resources.csv_paid_by
import divishare.composeapp.generated.resources.csv_payment
import divishare.composeapp.generated.resources.delete_expense
import divishare.composeapp.generated.resources.expense_delete_message
import divishare.composeapp.generated.resources.former_member
import divishare.composeapp.generated.resources.illustration_deleted
import divishare.composeapp.generated.resources.leave_group
import divishare.composeapp.generated.resources.leave_group_last_message
import divishare.composeapp.generated.resources.leave_group_message
import divishare.composeapp.generated.resources.no_expenses_yet
import divishare.composeapp.generated.resources.no_open_expenses
import divishare.composeapp.generated.resources.pending_refuse
import divishare.composeapp.generated.resources.pending_refuse_message
import divishare.composeapp.generated.resources.pending_withdraw
import divishare.composeapp.generated.resources.recurring_section
import divishare.composeapp.generated.resources.recurring_stop
import divishare.composeapp.generated.resources.recurring_stop_message
import divishare.composeapp.generated.resources.remind_text
import divishare.composeapp.generated.resources.remove_member
import divishare.composeapp.generated.resources.remove_member_confirm
import divishare.composeapp.generated.resources.remove_member_message
import divishare.composeapp.generated.resources.search_nothing
import divishare.composeapp.generated.resources.section_accounts
import divishare.composeapp.generated.resources.section_balance
import divishare.composeapp.generated.resources.section_expenses
import divishare.composeapp.generated.resources.section_payments
import divishare.composeapp.generated.resources.see_all
import divishare.composeapp.generated.resources.see_less
import divishare.composeapp.generated.resources.settlement_undo
import divishare.composeapp.generated.resources.settlement_undo_closed_message
import divishare.composeapp.generated.resources.settlement_undo_message
import divishare.composeapp.generated.resources.tool_activity
import divishare.composeapp.generated.resources.tool_more
import divishare.composeapp.generated.resources.tool_stats
import kotlin.math.abs
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ContentMaxWidth = DiviShareDimens.FormMaxWidth * 2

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
    val barInset = LocalBottomBarInset.current
    val listState = rememberLazyListState()

    Box(modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DiviShareDimens.ScreenPadding,
                top = DiviShareDimens.SpacingSmall,
                end = DiviShareDimens.ScreenPadding,
                // The last expense can be read above the button
                bottom = AddButtonRoom + barInset
            ),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                GroupSummaryCard(state, group.currency, approximateAmountText(abs(state.ownBalanceCents), group.currency, state.preferredCurrency, state.rates), onStatusClick = { onIntent(ProjectUiIntent.ClickBalanceStatus) })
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

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                    if (state.expenses.isNotEmpty()) {
                        ToolButton(Icons.Default.PieChart, stringResource(Res.string.tool_stats), Modifier.weight(1f)) { onIntent(ProjectUiIntent.ClickStats) }
                    }
                    ToolButton(Icons.Default.History, stringResource(Res.string.tool_activity), Modifier.weight(1f)) { onIntent(ProjectUiIntent.ClickActivity) }
                    ToolButton(Icons.Default.MoreHoriz, stringResource(Res.string.tool_more), Modifier.weight(1f)) { onIntent(ProjectUiIntent.ClickMore) }
                }
            }

            item { SectionHeader(stringResource(Res.string.section_balance)) }
            items(state.pendingPayments, key = { "pending-${it.id}" }) { PendingPaymentCard(it, state, group, onIntent) }
            if (state.transfers.isEmpty()) {
                if (state.pendingPayments.isEmpty()) item { AllSettledMessage() }
            } else {
                val transfers = state.orderedTransfers
                items(if (state.showAllTransfers) transfers else transfers.take(TRANSFERS_SHOWN), key = { "${it.fromMemberId}-${it.toMemberId}" }) { transfer ->
                    DebtRow(
                        transfer = transfer,
                        from = membersById[transfer.fromMemberId],
                        to = membersById[transfer.toMemberId],
                        currency = group.currency,
                        approximate = approximateAmountText(transfer.amountCents, group.currency, state.preferredCurrency, state.rates),
                        onClick = { onIntent(ProjectUiIntent.ClickTransfer(transfer)) }
                    )
                }
                if (transfers.size > TRANSFERS_SHOWN) {
                    item { SeeAllButton(transfers.size, state.showAllTransfers) { onIntent(ProjectUiIntent.ToggleAllTransfers) } }
                }
            }

            val payments = state.openPayments
            if (payments.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.section_payments)) }
                items(if (state.showAllPayments) payments else payments.take(PAYMENTS_SHOWN), key = { it.id }) { settlement ->
                    PaymentRow(
                        settlement = settlement,
                        from = membersById[settlement.payerId],
                        to = membersById[settlement.receiverId],
                        currency = group.currency,
                        onUndo = if (state.canUndo(settlement)) {
                            { onIntent(ProjectUiIntent.ClickUndoSettlement(settlement)) }
                        } else null
                    )
                }
                if (payments.size > PAYMENTS_SHOWN) {
                    item { SeeAllButton(payments.size, state.showAllPayments) { onIntent(ProjectUiIntent.ToggleAllPayments) } }
                }
            }

            if (state.recurring.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.recurring_section)) }
                items(state.recurring, key = { "repeat-${it.id}" }) { expense ->
                    RecurringRow(expense, group.currency, onStop = { onIntent(ProjectUiIntent.ClickStopRecurring(expense)) })
                }
            }

            item { SectionHeader(stringResource(Res.string.section_expenses)) }
            if (state.listedExpenses.size >= SEARCH_FROM) {
                item {
                    ExpenseSearch(
                        query = state.expenseQuery,
                        category = state.expenseCategory,
                        categories = state.expenseCategories,
                        onQueryChange = { onIntent(ProjectUiIntent.ExpenseQueryChanged(it)) },
                        onCategoryChange = { onIntent(ProjectUiIntent.ExpenseCategoryChanged(it)) }
                    )
                }
            }
            val found = state.foundExpenses
            if (found.isEmpty()) {
                item {
                    Text(
                        text = stringResource(
                            when {
                                state.listedExpenses.isEmpty() -> Res.string.no_expenses_yet
                                state.listedExpenses.all { it.isClosed } && state.expenseQuery.isBlank() && state.expenseCategory == null -> Res.string.no_open_expenses
                                else -> Res.string.search_nothing
                            }
                        ),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(found, key = { it.id }) { expense ->
                ExpenseRow(expense, state, membersById, group.currency) { onIntent(ProjectUiIntent.ClickExpense(expense.id)) }
            }

            val accounts = state.settledAccounts
            if (accounts.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.section_accounts)) }
                items(if (state.showAllAccounts) accounts else accounts.take(ACCOUNTS_SHOWN), key = { "account-${it.closedAt}" }) { account ->
                    SettledAccountRow(account, group) { onIntent(ProjectUiIntent.ClickAccount(account.closedAt)) }
                }
                if (accounts.size > ACCOUNTS_SHOWN) {
                    item { SeeAllButton(accounts.size, state.showAllAccounts) { onIntent(ProjectUiIntent.ToggleAllAccounts) } }
                }
            }
        }

        AddButton(
            text = stringResource(Res.string.add_expense),
            isExpanded = !listState.canScrollBackward || listState.lastScrolledBackward,
            onClick = { onIntent(ProjectUiIntent.ClickCreateExpense) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = DiviShareDimens.ScreenPadding)
        )
    }
}

@Composable
private fun SeeAllButton(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(if (isOpen) stringResource(Res.string.see_less) else stringResource(Res.string.see_all, count)) }
}

@Composable
private fun csvLabels(): CsvLabels {
    val categories = ExpenseCategory.entries.associateWith { stringResource(it.label) }
    return CsvLabels(
        date = stringResource(Res.string.csv_date), expense = stringResource(Res.string.csv_expense), category = stringResource(Res.string.csv_category),
        paidBy = stringResource(Res.string.csv_paid_by), amount = stringResource(Res.string.csv_amount), payment = stringResource(Res.string.csv_payment),
        former = stringResource(Res.string.former_member), categoryOf = { categories.getValue(it) }
    )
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
        val sharer = rememberTextSharer()
        val reminder = stringResource(
            Res.string.remind_text, members[selected.fromMemberId]?.displayName.orEmpty(), group.name, formatMoney(selected.amountCents, group.currency)
        )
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
            canRemind = state.canRemind(selected),
            isReminding = state.isReminding,
            onRemind = { onIntent(ProjectUiIntent.ClickRemind(selected.fromMemberId)) },
            onSendMessage = { sharer.share(reminder) },
            onMarkPaid = { onIntent(ProjectUiIntent.ClickSettle(selected, SettlementKind.PAID)) },
            onWaive = { onIntent(ProjectUiIntent.ClickSettle(selected, SettlementKind.WAIVED)) },
            onDismiss = { onIntent(ProjectUiIntent.DismissTransfer) }
        )
    }

    if (state.showStats && group != null) {
        StatsSheet(group = group, expenses = state.expenses, payments = state.settlements, ownMemberId = state.ownMemberId, onDismiss = { onIntent(ProjectUiIntent.DismissStats) })
    }

    state.recurringToStop?.let { expense ->
        CustomAlertDialog(
            title = stringResource(Res.string.recurring_stop),
            description = stringResource(Res.string.recurring_stop_message, expense.description),
            onDismiss = { onIntent(ProjectUiIntent.DismissStopRecurring) },
            onConfirm = { onIntent(ProjectUiIntent.ConfirmStopRecurring) },
            onCancel = { onIntent(ProjectUiIntent.DismissStopRecurring) }
        )
    }

    state.pendingSettlement?.let { pending ->
        val members = group?.members.orEmpty().associateBy { it.id }
        SettlementDialog(
            pending = pending,
            from = members[pending.transfer.fromMemberId]?.displayName.orEmpty(),
            to = members[pending.transfer.toMemberId]?.displayName.orEmpty(),
            currency = group?.currency.orEmpty(),
            isBusy = state.isRegisteringSettlement,
            mustConfirm = pending.kind == SettlementKind.PAID && group?.mustConfirm(pending.transfer.toMemberId, state.currentUserId) == true,
            onIntent = onIntent
        )
    }

    val account = state.shownAccount
    // One of its expenses is looked at in its place, and on closing it the account is there again
    if (account != null && group != null && state.openExpenseId == null) SettledAccountSheet(account, group, state, onIntent)

    val openExpense = state.openExpense
    if (openExpense != null && group != null) {
        ExpenseDetailSheet(expense = openExpense, group = group, state = state, onIntent = onIntent)
        if (state.showReceipt) ReceiptViewer(model = state.openReceipt ?: openExpense.receiptUrl, onDismiss = { onIntent(ProjectUiIntent.DismissReceipt) })
    }

    if (state.expenseToDelete != null) {
        CustomAlertDialog(
            description = stringResource(Res.string.expense_delete_message),
            illustration = Res.drawable.illustration_deleted,
            confirmText = stringResource(Res.string.delete_expense),
            destructive = true,
            onDismiss = { onIntent(ProjectUiIntent.DismissDeleteExpense) },
            onConfirm = { onIntent(ProjectUiIntent.ConfirmDeleteExpense) },
            onCancel = { onIntent(ProjectUiIntent.DismissDeleteExpense) }
        )
    }

    if (state.showMore && group != null) {
        val saver = rememberFileSaver()
        val csvLabels = csvLabels()
        MoreSheet(
            group = group,
            canExport = state.expenses.isNotEmpty(),
            canRecover = state.hasServerAccount,
            // Without an account nobody else registers anything
            reviewsPayments = state.reviewsPayments.takeIf { state.hasServerAccount },
            onExport = {
                val usesComma = deviceLanguageTag().startsWith("es")
                val file = groupCsv(group, state.expenses, state.settlements.filter { !it.isPending }, csvLabels, decimalComma = usesComma)
                saver.save(ExportedFile("${fileNameOf(group.name)}.csv", "text/csv", file))
                onIntent(ProjectUiIntent.DismissMore)
            },
            onIntent = onIntent
        )
    }

    state.edited?.let { EditGroupSheet(it, onIntent) }

    state.weightDrafts?.let { drafts -> if (group != null) UsualSplitSheet(group, drafts, state.writtenWeights, onIntent) }

    state.deleted?.let { DeletedSheet(it, group?.currency.orEmpty(), state.restoringId, onIntent) }

    state.settlementToUndo?.let { settlement ->
        val payer = group?.members?.firstOrNull { it.id == settlement.payerId }?.displayName ?: stringResource(Res.string.former_member)
        CustomAlertDialog(
            title = stringResource(
                when {
                    !settlement.isPending -> Res.string.settlement_undo
                    state.canConfirm(settlement) -> Res.string.pending_refuse
                    else -> Res.string.pending_withdraw
                }
            ),
            description = stringResource(
                when {
                    settlement.isPending && state.canConfirm(settlement) -> Res.string.pending_refuse_message
                    settlement.closedAt != null -> Res.string.settlement_undo_closed_message
                    else -> Res.string.settlement_undo_message
                },
                payer
            ),
            onDismiss = { onIntent(ProjectUiIntent.DismissUndoSettlement) },
            onConfirm = { onIntent(ProjectUiIntent.ConfirmUndoSettlement) },
            onCancel = { onIntent(ProjectUiIntent.DismissUndoSettlement) }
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
            onChooseUses = { onIntent(ProjectUiIntent.ClickInvitationUses) },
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
