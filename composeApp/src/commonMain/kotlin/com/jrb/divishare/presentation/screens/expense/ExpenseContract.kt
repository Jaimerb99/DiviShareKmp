package com.jrb.divishare.presentation.screens.expense

import com.jrb.divishare.domain.model.DEFAULT_CURRENCY
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.RepeatPeriod
import com.jrb.divishare.domain.model.TicketItem
import com.jrb.divishare.domain.model.payerAmounts
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.utils.smallestShare
import com.jrb.divishare.utils.toCentsOrNull
import kotlin.math.abs
import kotlinx.datetime.LocalDate

data class ExpenseParticipantState(
    val member: GroupMember,
    val isSelected: Boolean = true,
    val percentage: String = "",
    val amount: String = ""
)

/** USUAL: with the parts that the group has chosen for its people. */
enum class ShareMode { EQUAL, USUAL, BY_HAND, BY_ITEMS }

/** A product as it is being typed. */
data class ItemDraft(val id: String, val name: String = "", val amount: String = "", val memberIds: Set<String> = emptySet()) {
    val cents: Long get() = amount.toCentsOrNull() ?: 0L
    val isEmpty: Boolean get() = name.isBlank() && amount.isBlank() && memberIds.isEmpty()
    val isComplete: Boolean get() = cents > 0 && memberIds.isNotEmpty()
}

data class ExpenseUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val groupId: String = "",
    // Currency of the group: every amount of the expense is in it
    val currency: String = DEFAULT_CURRENCY,
    val expenseId: String? = null,
    val expenseName: String = "",
    val totalAmount: String = "",
    val shareMode: ShareMode = ShareMode.EQUAL,
    // The group has a usual split that is not in equal shares
    val hasUsualSplit: Boolean = false,
    val payerId: String? = null,
    // Several people put the money in. [payerTyped] only has what has been typed: the others put in what is missing
    val hasSeveralPayers: Boolean = false,
    val payerIds: List<String> = emptyList(),
    val payerTyped: Map<String, String> = emptyMap(),
    // The products of the ticket that count now, and those of the sheet while it is open
    val items: List<TicketItem> = emptyList(),
    val drafts: List<ItemDraft>? = null,
    // The day of the expense. Null until it is chosen: it is that of the moment it is saved
    val day: LocalDate? = null,
    val showDayPicker: Boolean = false,
    val participants: List<ExpenseParticipantState> = emptyList(),
    val category: ExpenseCategory = ExpenseCategory.GENERAL,
    // Null when it is only added once
    val repeat: RepeatPeriod? = null,
    // It is the server that repeats it
    val canRepeat: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    // The server keeps the receipt only for accounts that exist on it
    val canAttachReceipt: Boolean = false,
    // Address of the picture on the server, and the one taken on this device that has not been uploaded yet
    val receiptUrl: String? = null,
    val receiptBytes: ByteArray? = null,
    val isRotatingReceipt: Boolean = false,
    val showReceiptSheet: Boolean = false,
    val showReceiptViewer: Boolean = false
) : BaseContract.UiState {
    val isEditing: Boolean get() = expenseId != null
    val shareModes: List<ShareMode> get() = ShareMode.entries.filter { it != ShareMode.USUAL || hasUsualSplit || shareMode == ShareMode.USUAL }
    val totalCents: Long get() = totalAmount.toCentsOrNull() ?: 0L

    /** What each payer puts in: what they have typed, and what is missing among the others. */
    val payerCents: Map<String, Long?> get() = payerAmounts(payerIds, payerTyped.mapValues { it.value.toCentsOrNull() }, totalCents, smallestShare(currency))

    /** What nobody has put in yet; negative when it is more than the total. */
    val leftToPay: Long get() = if (!hasSeveralPayers || totalCents <= 0) 0 else totalCents - payerCents.values.sumOf { it ?: 0L }
    val hasReceipt: Boolean get() = receiptBytes != null || receiptUrl != null

    /** What is still nobody's when it is shared by hand; negative when it is more than the total. The cents of rounding do not count. */
    val leftToShare: Long
        get() {
            val total = totalAmount.toCentsOrNull() ?: return 0
            if (shareMode != ShareMode.BY_HAND || total <= 0) return 0
            val chosen = participants.filter { it.isSelected }
            val left = total - chosen.sumOf { it.amount.toCentsOrNull() ?: 0 }
            return if (abs(left) <= chosen.size) 0 else left
        }
}

sealed class ExpenseUiIntent : BaseContract.UiIntent {
    data class LoadExpense(val groupId: String, val expenseId: String?) : ExpenseUiIntent()
    data class NameChanged(val name: String) : ExpenseUiIntent()
    data class AmountChanged(val amount: String) : ExpenseUiIntent()
    data class ShareModeChanged(val mode: ShareMode) : ExpenseUiIntent()
    data class PayerChanged(val memberId: String) : ExpenseUiIntent()
    data object ToggleSeveralPayers : ExpenseUiIntent()
    data class PayerAmountChanged(val memberId: String, val amount: String) : ExpenseUiIntent()
    data class DayChanged(val day: LocalDate) : ExpenseUiIntent()
    data object ClickOtherDay : ExpenseUiIntent()
    data object DismissDayPicker : ExpenseUiIntent()

    data object ClickItems : ExpenseUiIntent()
    data object AddItem : ExpenseUiIntent()
    data class ItemChanged(val item: ItemDraft) : ExpenseUiIntent()
    data class RemoveItem(val id: String) : ExpenseUiIntent()
    data object DismissItems : ExpenseUiIntent()

    /** [unnamed] is what a product is called when nobody has written its name. */
    data class ConfirmItems(val unnamed: String, val useSumAsTotal: Boolean) : ExpenseUiIntent()
    data class CategoryChanged(val category: ExpenseCategory) : ExpenseUiIntent()
    data class RepeatChanged(val period: RepeatPeriod?) : ExpenseUiIntent()
    data class ToggleParticipant(val memberId: String) : ExpenseUiIntent()
    data class ParticipantPercentageChanged(val memberId: String, val percentage: String) : ExpenseUiIntent()
    data class ParticipantAmountChanged(val memberId: String, val amount: String) : ExpenseUiIntent()

    data object ClickReceipt : ExpenseUiIntent()
    data object DismissReceiptSheet : ExpenseUiIntent()
    data class ReceiptPicked(val bytes: ByteArray) : ExpenseUiIntent()
    data object RotateReceipt : ExpenseUiIntent()
    data object RemoveReceipt : ExpenseUiIntent()
    data object ClickReceiptPreview : ExpenseUiIntent()
    data object DismissReceiptViewer : ExpenseUiIntent()

    data object ClickSave : ExpenseUiIntent()
    data object ClickDelete : ExpenseUiIntent()
    data object ConfirmDelete : ExpenseUiIntent()
    data object DismissDelete : ExpenseUiIntent()
}

sealed class ExpenseUiEffect : BaseContract.UiEffect {
    data object NavigateBack : ExpenseUiEffect()
    data class ShowError(val message: UiText) : ExpenseUiEffect()
}
