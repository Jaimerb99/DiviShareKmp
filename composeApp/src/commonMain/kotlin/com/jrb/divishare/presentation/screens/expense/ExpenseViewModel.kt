package com.jrb.divishare.presentation.screens.expense

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.CHOSEN_GENERAL_CATEGORY
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.model.NewSplit
import com.jrb.divishare.domain.model.Payer
import com.jrb.divishare.domain.model.TicketItem
import com.jrb.divishare.domain.model.sharesByItems
import com.jrb.divishare.domain.model.sharesByWeight
import com.jrb.divishare.domain.model.shownCategory
import com.jrb.divishare.domain.model.suggestCategory
import com.jrb.divishare.domain.repo.ExpenseRepository
import com.jrb.divishare.domain.repo.GroupRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.platform.compressImage
import com.jrb.divishare.platform.rotateImage
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.MAX_AMOUNT_CENTS
import com.jrb.divishare.utils.atThisTime
import com.jrb.divishare.utils.cleanAmountInput
import com.jrb.divishare.utils.cutTo
import com.jrb.divishare.utils.dayOf
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.formatPercentage
import com.jrb.divishare.utils.generateUuid
import com.jrb.divishare.utils.giveOutRounding
import com.jrb.divishare.utils.pieceOf
import com.jrb.divishare.utils.smallestShare
import com.jrb.divishare.utils.splitCentsEqually
import com.jrb.divishare.utils.toCentsOrNull
import com.jrb.divishare.utils.toPercentageOrNull
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.expense_error_amount
import divishare.composeapp.generated.resources.expense_error_amount_max
import divishare.composeapp.generated.resources.expense_error_items
import divishare.composeapp.generated.resources.expense_error_name
import divishare.composeapp.generated.resources.expense_error_participants
import divishare.composeapp.generated.resources.expense_error_payer
import divishare.composeapp.generated.resources.expense_error_payers
import divishare.composeapp.generated.resources.expense_error_percentages
import divishare.composeapp.generated.resources.expense_error_shares
import divishare.composeapp.generated.resources.profile_photo_invalid
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource

private const val FULL_PERCENTAGE = 100.0
// The server keeps up to 255 characters
private const val EXPENSE_NAME_MAX_LENGTH = 255
private const val ITEM_NAME_MAX_LENGTH = 100
private const val MAX_ITEMS = 200
// Enough to read the small print of a ticket; the server accepts up to 5 MB
private const val RECEIPT_MAX_SIDE = 2560
private const val RECEIPT_QUALITY = 85
private const val QUARTERS = 4
private const val RECEIPT_MAX_BYTES = 3_500_000
private const val RECEIPT_FALLBACK_SIDE = 1920
private const val RECEIPT_FALLBACK_QUALITY = 75

class ExpenseViewModel(
    private val groupRepository: GroupRepository,
    private val expenseRepository: ExpenseRepository,
    private val userRepository: UserRepository
) : BaseViewModel<ExpenseUiState, ExpenseUiIntent, ExpenseUiEffect>() {

    override val initialState = ExpenseUiState()

    // The picture before being turned and how many quarters: it is always turned from here, so it does not lose quality each time
    private var straightReceipt: ByteArray? = null
    private var receiptQuarters = 0

    // When it was, as it is kept: the day alone does not say the time
    private var savedAt: Long? = null

    // Once the person has chosen one, the name no longer changes it
    private var hasChosenCategory = false

    override fun reduce(intent: ExpenseUiIntent) {
        when (intent) {
            is ExpenseUiIntent.LoadExpense -> load(intent.groupId, intent.expenseId)
            is ExpenseUiIntent.NameChanged -> updateState {
                val suggested = if (hasChosenCategory) null else suggestCategory(intent.name)
                copy(expenseName = intent.name.cutTo(EXPENSE_NAME_MAX_LENGTH), category = suggested ?: if (hasChosenCategory) category else ExpenseCategory.GENERAL)
            }
            is ExpenseUiIntent.CategoryChanged -> {
                hasChosenCategory = true
                updateState { copy(category = intent.category) }
            }
            is ExpenseUiIntent.RepeatChanged -> updateState { copy(repeat = intent.period) }
            is ExpenseUiIntent.AmountChanged -> {
                updateState { copy(totalAmount = intent.amount.cleanAmountInput()) }
                refreshShares()
            }
            is ExpenseUiIntent.ShareModeChanged -> chooseShareMode(intent.mode)
            is ExpenseUiIntent.PayerChanged -> choosePayer(intent.memberId)
            is ExpenseUiIntent.ToggleSeveralPayers -> updateState {
                if (hasSeveralPayers) copy(hasSeveralPayers = false, payerId = mainPayer() ?: payerId, payerIds = emptyList(), payerTyped = emptyMap())
                else copy(hasSeveralPayers = true, payerIds = listOfNotNull(payerId))
            }
            is ExpenseUiIntent.PayerAmountChanged -> updateState {
                val amount = intent.amount.cleanAmountInput()
                copy(payerTyped = if (amount.isEmpty()) payerTyped - intent.memberId else payerTyped + (intent.memberId to amount))
            }
            is ExpenseUiIntent.DayChanged -> updateState { copy(day = intent.day, showDayPicker = false) }
            is ExpenseUiIntent.ClickOtherDay -> updateState { copy(showDayPicker = true) }
            is ExpenseUiIntent.DismissDayPicker -> updateState { copy(showDayPicker = false) }
            is ExpenseUiIntent.ClickItems -> openItems()
            is ExpenseUiIntent.AddItem -> updateState { copy(drafts = drafts.orEmpty() + ItemDraft(generateUuid())) }
            is ExpenseUiIntent.ItemChanged -> updateState {
                val changed = intent.item.copy(name = intent.item.name.cutTo(ITEM_NAME_MAX_LENGTH), amount = intent.item.amount.cleanAmountInput())
                copy(drafts = drafts?.map { if (it.id == changed.id) changed else it })
            }
            is ExpenseUiIntent.RemoveItem -> updateState { copy(drafts = drafts?.filter { it.id != intent.id }) }
            is ExpenseUiIntent.DismissItems -> updateState { copy(drafts = null) }
            is ExpenseUiIntent.ConfirmItems -> useItems(intent.unnamed, intent.useSumAsTotal)
            is ExpenseUiIntent.ToggleParticipant -> if (currentState.shareMode != ShareMode.BY_ITEMS) {
                changeParticipant(intent.memberId) { copy(isSelected = !isSelected && (currentState.shareMode != ShareMode.USUAL || member.weight > 0)) }
                refreshShares()
            }
            is ExpenseUiIntent.ParticipantPercentageChanged -> changePercentage(intent.memberId, intent.percentage.cleanAmountInput())
            is ExpenseUiIntent.ParticipantAmountChanged -> changeAmount(intent.memberId, intent.amount.cleanAmountInput())
            is ExpenseUiIntent.ClickReceipt -> updateState { copy(showReceiptSheet = true) }
            is ExpenseUiIntent.DismissReceiptSheet -> updateState { copy(showReceiptSheet = false) }
            is ExpenseUiIntent.ReceiptPicked -> chooseReceipt(intent.bytes)
            is ExpenseUiIntent.RotateReceipt -> rotateReceipt()
            is ExpenseUiIntent.RemoveReceipt -> {
                straightReceipt = null
                updateState { copy(receiptBytes = null, receiptUrl = null) }
            }
            is ExpenseUiIntent.ClickReceiptPreview -> updateState { copy(showReceiptViewer = true) }
            is ExpenseUiIntent.DismissReceiptViewer -> updateState { copy(showReceiptViewer = false) }
            is ExpenseUiIntent.ClickSave -> save()
            is ExpenseUiIntent.ClickDelete -> updateState { copy(showDeleteConfirmation = isEditing) }
            is ExpenseUiIntent.DismissDelete -> updateState { copy(showDeleteConfirmation = false) }
            is ExpenseUiIntent.ConfirmDelete -> delete()
        }
    }

    private fun load(groupId: String, expenseId: String?) {
        // The screen asks again when it comes back to the front, and by then something may have been typed
        if (groupId.isBlank() || (groupId == currentState.groupId && expenseId == currentState.expenseId)) return
        updateState { copy(isLoading = true, groupId = groupId, expenseId = expenseId) }

        viewModelScope.launch {
            val group = groupRepository.observeGroup(groupId).filterNotNull().first()
            val expense = expenseId?.let { expenseRepository.getExpense(it) }
            savedAt = expense?.createdAt
            hasChosenCategory = expense != null
            val canAttachReceipt = !userRepository.observeIsLocalAccount().first()
            val pendingReceipt = expenseId?.let { expenseRepository.getPendingReceipt(it) }
            updateState { copy(canAttachReceipt = canAttachReceipt, canRepeat = canAttachReceipt && expense == null, receiptBytes = pendingReceipt) }

            if (expense == null) {
                val profile = userRepository.observeProfile().first()
                val me = profile?.let { group.memberOf(it.id) }
                updateState {
                    copy(
                        isLoading = false,
                        currency = group.currency,
                        payerId = (me ?: group.members.firstOrNull())?.id,
                        participants = group.members.map { ExpenseParticipantState(it, isSelected = !it.hasLeft && (!group.hasUsualSplit || it.weight > 0)) },
                        hasUsualSplit = group.hasUsualSplit,
                        shareMode = if (group.hasUsualSplit) ShareMode.USUAL else ShareMode.EQUAL
                    )
                }
            } else {
                updateState { fillFrom(expense, group) }
                // Somebody who is no longer in the group: what fell to them goes to the others
                if (expense.splits.any { group.memberById(it.owedById) == null }) refreshShares()
                followServerReceipt(groupId, expense.id, expense.receiptUrl)
            }
        }
    }

    // The picture changes when someone else replaces it, but never over one the person is working with
    private fun followServerReceipt(groupId: String, expenseId: String, knownUrl: String?) {
        viewModelScope.launch {
            var serverUrl = knownUrl
            expenseRepository.observeExpenses(groupId)
                .map { expenses -> expenses.firstOrNull { it.id == expenseId }?.receiptUrl }
                .distinctUntilChanged()
                .collect { url ->
                    if (url == serverUrl) return@collect
                    val untouched = currentState.receiptBytes == null && currentState.receiptUrl == serverUrl
                    serverUrl = url
                    if (untouched) updateState { copy(receiptUrl = url) }
                }
        }
    }

    private fun Group.memberById(id: String) = members.firstOrNull { it.id == id }

    private fun ExpenseUiState.fillFrom(expense: Expense, group: Group): ExpenseUiState {
        val splitsByMember = expense.splits.associateBy { it.owedById }
        val participants = group.members.map { member ->
            val split = splitsByMember[member.id]
            ExpenseParticipantState(
                member = member,
                isSelected = split != null,
                percentage = split?.let { formatPercentage(it.percentage) }.orEmpty(),
                amount = split?.amountCents?.formatCents().orEmpty()
            )
        }
        val smallest = smallestShare(group.currency)
        val shares = expense.splits.map { it.amountCents }.sorted()
        // The first versions shared the yens to the cent
        val isEqual = listOf(smallest, 1).any { splitCentsEqually(expense.amountCents, shares.size, it).sorted() == shares }
        val weights = group.members.filter { it.id in splitsByMember }.associate { it.id to it.weight }
        val isUsual = group.hasUsualSplit && expense.splits.associate { it.owedById to it.amountCents } == sharesByWeight(weights, expense.amountCents, smallest)
        return copy(
            isLoading = false,
            currency = group.currency,
            expenseName = expense.description,
            totalAmount = expense.amountCents.formatCents(),
            shareMode = when {
                expense.items.isNotEmpty() -> ShareMode.BY_ITEMS
                isUsual -> ShareMode.USUAL
                isEqual -> ShareMode.EQUAL
                else -> ShareMode.BY_HAND
            },
            hasUsualSplit = group.hasUsualSplit,
            items = expense.items.map { item -> item.copy(memberIds = item.memberIds.filter { group.memberById(it) != null }) },
            day = dayOf(expense.createdAt),
            hasSeveralPayers = expense.payers.isNotEmpty(),
            payerIds = expense.payers.map { it.memberId }.filter { group.memberById(it) != null },
            payerTyped = expense.payers.associate { it.memberId to it.amountCents.formatCents() },
            payerId = expense.paidById.takeIf { group.memberById(it) != null },
            category = expense.shownCategory,
            participants = participants,
            receiptUrl = expense.receiptUrl
        )
    }

    // The products are asked for first: until there are some, it goes on being shared as it was
    private fun chooseShareMode(mode: ShareMode) {
        if (mode == ShareMode.BY_ITEMS) return openItems()
        if (mode == currentState.shareMode) return
        updateState {
            // Leaving the products, or people without a part in the usual split, everybody who is in the group comes back.
            // By hand it starts from what there was: somebody without an amount would have to be taken out
            val isAnotherList = mode != ShareMode.BY_HAND && (shareMode == ShareMode.BY_ITEMS || shareMode == ShareMode.USUAL && participants.any { !it.isSelected && it.member.weight == 0.0 })
            copy(
                shareMode = mode,
                items = emptyList(),
                participants = participants.map {
                    val isIn = if (isAnotherList) !it.member.hasLeft else it.isSelected
                    it.copy(isSelected = isIn && (mode != ShareMode.USUAL || it.member.weight > 0))
                }
            )
        }
        refreshShares()
    }

    private fun openItems() = updateState { copy(drafts = items.map { it.toDraft() } + ItemDraft(generateUuid())) }

    private fun changeParticipant(memberId: String, change: ExpenseParticipantState.() -> ExpenseParticipantState) {
        updateState { copy(participants = participants.map { if (it.member.id == memberId) it.change() else it }) }
    }

    // With several, touching one puts them in or takes them out; there is always somebody left
    private fun choosePayer(memberId: String) = updateState {
        when {
            !hasSeveralPayers -> copy(payerId = memberId)
            memberId !in payerIds -> copy(payerIds = payerIds + memberId)
            payerIds.size == 1 -> this
            else -> copy(payerIds = payerIds - memberId, payerTyped = payerTyped - memberId)
        }
    }

    // Whoever put in the most
    private fun ExpenseUiState.mainPayer(): String? = payerCents.maxByOrNull { it.value ?: 0L }?.key

    private fun TicketItem.toDraft() = ItemDraft(generateUuid(), name, amountCents.formatCents(), memberIds.toSet())

    private fun useItems(unnamed: String, useSumAsTotal: Boolean) {
        val drafts = currentState.drafts.orEmpty().filter { !it.isEmpty }
        if (drafts.any { !it.isComplete }) return
        val order = currentState.participants.map { it.member.id }
        val items = drafts.mapIndexed { index, draft ->
            TicketItem(draft.name.trim().ifEmpty { "$unnamed ${index + 1}" }, draft.cents, order.filter { it in draft.memberIds })
        }
        updateState {
            copy(
                drafts = null,
                items = items,
                shareMode = when {
                    items.isNotEmpty() -> ShareMode.BY_ITEMS
                    // Nothing was written: it goes on as it was
                    shareMode != ShareMode.BY_ITEMS -> shareMode
                    else -> ShareMode.EQUAL
                },
                totalAmount = if (items.isNotEmpty() && (useSumAsTotal || totalCents <= 0)) items.sumOf { it.amountCents }.formatCents() else totalAmount,
                // Back to equal shares, everybody who is still in the group
                participants = if (items.isEmpty() && shareMode == ShareMode.BY_ITEMS) participants.map { it.copy(isSelected = !it.member.hasLeft) } else participants
            )
        }
        refreshShares()
    }

    private fun categoryKey(state: ExpenseUiState): String =
        if (state.category == ExpenseCategory.GENERAL && hasChosenCategory) CHOSEN_GENERAL_CATEGORY else state.category.key

    private fun totalCents(): Long = currentState.totalAmount.toCentsOrNull() ?: 0L

    // The cents that do not divide are given out, so the sum is always exact
    private fun refreshShares() {
        val total = totalCents()
        val smallest = smallestShare(currentState.currency)
        if (currentState.shareMode == ShareMode.BY_HAND) return
        if (currentState.shareMode == ShareMode.BY_ITEMS) {
            val shares = sharesByItems(currentState.items, total, smallest)
            updateState {
                copy(participants = participants.map { participant ->
                    val cents = shares[participant.member.id]
                    if (cents == null || total == 0L) participant.copy(isSelected = cents != null, amount = "", percentage = "")
                    else participant.copy(isSelected = true, amount = cents.formatCents(), percentage = formatPercentage(cents * FULL_PERCENTAGE / total))
                })
            }
            return
        }
        val selected = currentState.participants.filter { it.isSelected }
        val sharesByMember = if (currentState.shareMode == ShareMode.USUAL) sharesByWeight(selected.associate { it.member.id to it.member.weight }, total, smallest)
        else selected.map { it.member.id }.zip(splitCentsEqually(total, selected.size, smallest)).toMap()

        updateState {
            copy(
                participants = participants.map { participant ->
                    val cents = sharesByMember[participant.member.id]
                    if (cents == null || total == 0L) {
                        participant.copy(amount = "", percentage = "")
                    } else {
                        participant.copy(amount = cents.formatCents(), percentage = formatPercentage(cents * FULL_PERCENTAGE / total))
                    }
                }
            )
        }
    }

    private fun changePercentage(memberId: String, text: String) {
        val total = totalCents()
        val percentage = text.toPercentageOrNull()
        val piece = pieceOf(total, smallestShare(currentState.currency))
        changeParticipant(memberId) {
            val cents = if (percentage != null && total > 0) (total * percentage / FULL_PERCENTAGE / piece).roundToLong() * piece else null
            copy(percentage = text, amount = cents?.formatCents() ?: amount)
        }
    }

    private fun changeAmount(memberId: String, text: String) {
        val total = totalCents()
        val cents = text.toCentsOrNull()
        changeParticipant(memberId) {
            copy(
                amount = text,
                percentage = if (cents != null && total > 0) formatPercentage(cents * FULL_PERCENTAGE / total) else percentage
            )
        }
    }

    // Null when something is missing or the shares do not add up to the total
    private fun buildSplits(total: Long): List<NewSplit>? {
        val selected = currentState.participants.filter { it.isSelected }
        if (selected.isEmpty()) return null
        val amounts = selected.map { it.amount.toCentsOrNull() ?: return null }
        // A participant that only has the amount has no percentage typed: then there is no rounding to give out
        val percentages = selected.map { it.percentage.toPercentageOrNull() ?: 0.0 }
        val shares = giveOutRounding(amounts, percentages, total, pieceOf(total, smallestShare(currentState.currency))) ?: return null
        return selected.zip(shares).map { (participant, cents) ->
            NewSplit(participant.member.id, cents, cents * FULL_PERCENTAGE / total)
        }
    }

    private fun validationError(name: String, total: Long): StringResource? {
        val state = currentState
        val selected = state.participants.filter { it.isSelected }
        return when {
            name.isBlank() -> Res.string.expense_error_name
            total <= 0 -> Res.string.expense_error_amount
            total > MAX_AMOUNT_CENTS -> Res.string.expense_error_amount_max
            state.payerId == null -> Res.string.expense_error_payer
            state.leftToPay != 0L || (state.hasSeveralPayers && state.payerCents.values.any { it == null }) -> Res.string.expense_error_payers
            state.items.size > MAX_ITEMS -> Res.string.expense_error_items
            selected.isEmpty() -> Res.string.expense_error_participants
            buildSplits(total) == null ->
                if (state.shareMode != ShareMode.BY_HAND) Res.string.expense_error_shares else Res.string.expense_error_percentages
            else -> null
        }
    }

    // The picture keeps the detail of a ticket: it is saved on the device and waits in the queue until the server has it
    private fun chooseReceipt(source: ByteArray) {
        updateState { copy(showReceiptSheet = false) }
        viewModelScope.launch {
            val jpeg = withContext(Dispatchers.Default) {
                compressImage(source, RECEIPT_MAX_SIDE, RECEIPT_QUALITY)?.let { full ->
                    // A picture that is still too heavy is made smaller before it waits for the server
                    if (full.size <= RECEIPT_MAX_BYTES) full
                    else compressImage(source, RECEIPT_FALLBACK_SIDE, RECEIPT_FALLBACK_QUALITY) ?: full
                }
            }
            if (jpeg == null) {
                sendEffect(ExpenseUiEffect.ShowError(UiText.Resource(Res.string.profile_photo_invalid)))
            } else {
                straightReceipt = null
                updateState { copy(receiptBytes = jpeg) }
            }
        }
    }

    // One that is already on the server is brought here, and goes back turned when the expense is saved
    private fun rotateReceipt() {
        val state = currentState
        if (state.isRotatingReceipt || !state.hasReceipt) return
        updateState { copy(isRotatingReceipt = true) }
        viewModelScope.launch {
            val source = straightReceipt ?: state.receiptBytes ?: when (val download = expenseRepository.downloadReceipt(state.receiptUrl.orEmpty())) {
                is DiviResult.Success -> download.data
                is DiviResult.Error -> {
                    updateState { copy(isRotatingReceipt = false) }
                    sendEffect(ExpenseUiEffect.ShowError(download.error.toUiText()))
                    return@launch
                }
            }
            if (straightReceipt == null) receiptQuarters = 0
            val quarters = (receiptQuarters + 1) % QUARTERS
            val turned = withContext(Dispatchers.Default) { if (quarters == 0) source else rotateImage(source, quarters, RECEIPT_QUALITY) }
            // Removed or changed for another one meanwhile
            val isStillThere = currentState.receiptBytes === state.receiptBytes && currentState.receiptUrl == state.receiptUrl
            if (turned != null && isStillThere) {
                straightReceipt = source
                receiptQuarters = quarters
                updateState { copy(receiptBytes = turned) }
            }
            updateState { copy(isRotatingReceipt = false) }
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun save() {
        val state = currentState
        if (state.isSaving) return

        val name = state.expenseName.trim()
        val total = totalCents()
        validationError(name, total)?.let {
            sendEffect(ExpenseUiEffect.ShowError(UiText.Resource(it)))
            return
        }
        val splits = buildSplits(total) ?: return
        val payers = if (!state.hasSeveralPayers) emptyList()
        else state.payerCents.mapNotNull { (memberId, cents) -> cents?.takeIf { it > 0 }?.let { Payer(memberId, it) } }
        // When only one has put money in, it is an expense like any other
        val payerId = payers.maxByOrNull { it.amountCents }?.memberId ?: state.payerId ?: return
        val severalPayers = payers.takeIf { it.size > 1 }.orEmpty()
        val items = if (state.shareMode == ShareMode.BY_ITEMS) state.items else emptyList()
        val date = state.day?.takeIf { day -> savedAt?.let(::dayOf) != day }?.let { atThisTime(it) }

        updateState { copy(isSaving = true) }
        viewModelScope.launch {
            val expenseId = state.expenseId
            val result = if (expenseId == null) {
                expenseRepository.createExpense(
                    NewExpense(
                        groupId = state.groupId, paidById = payerId, description = name, amountCents = total,
                        category = categoryKey(state), splits = splits, repeat = state.repeat,
                        payers = severalPayers, items = items, createdAt = date,
                        receiptBase64 = state.receiptBytes?.let { Base64.encode(it) }
                    )
                )
            } else {
                expenseRepository.updateExpense(
                    expenseId,
                    state.groupId,
                    ExpenseChanges(
                        paidById = payerId,
                        description = name,
                        amountCents = total,
                        category = categoryKey(state),
                        splits = splits,
                        receiptUrl = state.receiptUrl,
                        receiptBase64 = state.receiptBytes?.let { Base64.encode(it) },
                        payers = severalPayers,
                        items = items,
                        createdAt = date
                    )
                )
            }
            finish(result)
        }
    }

    private fun delete() {
        val expenseId = currentState.expenseId ?: return
        if (currentState.isSaving) return
        updateState { copy(isSaving = true, showDeleteConfirmation = false) }
        viewModelScope.launch { finish(expenseRepository.deleteExpense(expenseId)) }
    }

    private fun finish(result: DiviResult<Unit>) {
        when (result) {
            // It goes on saving until the screen is gone: another tap meanwhile would add the expense again
            is DiviResult.Success -> sendEffect(ExpenseUiEffect.NavigateBack)
            is DiviResult.Error -> {
                updateState { copy(isSaving = false) }
                sendEffect(ExpenseUiEffect.ShowError(result.error.toUiText()))
            }
        }
    }
}
