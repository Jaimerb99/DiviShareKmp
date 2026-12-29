package com.jrb.divishare.presentation.screens.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.ActivityAction
import com.jrb.divishare.domain.model.ActivityEntity
import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.ActivityPayment
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.SettlementMethod
import com.jrb.divishare.presentation.component.avatarColorFor
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatMillisTime
import com.jrb.divishare.utils.formatMoney
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_expense_create
import divishare.composeapp.generated.resources.activity_expense_create_named
import divishare.composeapp.generated.resources.activity_expense_delete
import divishare.composeapp.generated.resources.activity_expense_delete_named
import divishare.composeapp.generated.resources.activity_expense_restore
import divishare.composeapp.generated.resources.activity_expense_restore_named
import divishare.composeapp.generated.resources.activity_expense_update
import divishare.composeapp.generated.resources.activity_expense_update_named
import divishare.composeapp.generated.resources.activity_group_create
import divishare.composeapp.generated.resources.activity_group_update
import divishare.composeapp.generated.resources.activity_guest_name
import divishare.composeapp.generated.resources.activity_member_create
import divishare.composeapp.generated.resources.activity_member_create_named
import divishare.composeapp.generated.resources.activity_member_delete
import divishare.composeapp.generated.resources.activity_member_delete_named
import divishare.composeapp.generated.resources.activity_member_join
import divishare.composeapp.generated.resources.activity_member_leave
import divishare.composeapp.generated.resources.activity_payment_changed
import divishare.composeapp.generated.resources.activity_payment_confirmed
import divishare.composeapp.generated.resources.activity_payment_paid
import divishare.composeapp.generated.resources.activity_payment_received
import divishare.composeapp.generated.resources.activity_payment_registered
import divishare.composeapp.generated.resources.activity_payment_undone
import divishare.composeapp.generated.resources.activity_payment_waived
import divishare.composeapp.generated.resources.activity_payment_waived_for
import divishare.composeapp.generated.resources.activity_receipt_create
import divishare.composeapp.generated.resources.activity_receipt_create_named
import divishare.composeapp.generated.resources.activity_receipt_delete
import divishare.composeapp.generated.resources.activity_receipt_delete_named
import divishare.composeapp.generated.resources.activity_receipt_update
import divishare.composeapp.generated.resources.activity_receipt_update_named
import divishare.composeapp.generated.resources.activity_settlement_confirm
import divishare.composeapp.generated.resources.activity_settlement_create
import divishare.composeapp.generated.resources.activity_settlement_delete
import divishare.composeapp.generated.resources.activity_settlement_update
import divishare.composeapp.generated.resources.activity_unknown
import divishare.composeapp.generated.resources.activity_unknown_actor
import divishare.composeapp.generated.resources.ic_crown
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val CROWN_ID = "crown"
// How much of white is mixed into the avatar colors on a dark theme so the names stay readable
private const val DARK_NAME_LIGHTEN = 0.4f
private val ActionIconSize = 36.dp
private val CrownSize = 16.sp

/** One line of the log: what was done (icon and text), by whom (name in their color, crown for the creator) and when. */
@Composable
fun ActivityRow(entry: ActivityEntry, creatorId: String, members: List<GroupMember>, settlements: Map<String, Settlement>, currency: String) {
    val actor = entry.actorName ?: stringResource(Res.string.activity_unknown_actor)
    val line = entry.line(members, settlements)
    val details = line.details.map { if (it.isGuest) stringResource(Res.string.activity_guest_name, it.text) else it.text }
    val message = stringResource(line.message, actor, *details.toTypedArray())
    val isDark = DiviShareTheme.isDark
    val actorColor = avatarColorFor(entry.actorUserId).let { if (isDark) lerp(it, Color.White, DARK_NAME_LIGHTEN) else it }
    val isCreator = entry.actorUserId == creatorId

    val text = remember(message, actor, actorColor, isCreator) {
        buildAnnotatedString {
            val start = message.indexOf(actor)
            if (start < 0) {
                append(message)
            } else {
                append(message.substring(0, start))
                withStyle(SpanStyle(color = actorColor, fontWeight = FontWeight.Bold)) { append(actor) }
                if (isCreator) {
                    append(" ")
                    appendInlineContent(CROWN_ID, "*")
                }
                append(message.substring(start + actor.length))
            }
        }
    }
    val crown = mapOf(
        CROWN_ID to InlineTextContent(Placeholder(CrownSize, CrownSize, PlaceholderVerticalAlign.TextCenter)) {
            Icon(painter = painterResource(Res.drawable.ic_crown), contentDescription = null, tint = Color.Unspecified)
        }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        ActionIcon(entry, line.icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, inlineContent = crown, style = MaterialTheme.typography.bodyMedium)
            // The figure is what is looked for in a payment
            entry.paymentIn(settlements)?.let { Text(text = formatMoney(it.amountCents, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            entry.changes.forEach { change ->
                change.inWords(currency)?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }
            }
            Text(
                text = formatMillisTime(entry.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActionIcon(entry: ActivityEntry, icon: ImageVector) {
    val (container, tint) = entry.actionColors(MaterialTheme.colorScheme)
    Box(
        modifier = Modifier.size(ActionIconSize).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

private fun ActivityEntry.actionColors(scheme: ColorScheme): Pair<Color, Color> = when (action) {
    ActivityAction.CREATE, ActivityAction.JOIN, ActivityAction.RESTORE, ActivityAction.CONFIRM -> scheme.primaryContainer to scheme.onPrimaryContainer
    ActivityAction.DELETE -> scheme.errorContainer to scheme.onErrorContainer
    else -> scheme.surfaceVariant to scheme.onSurfaceVariant
}

/** A name written in a line; somebody without an account is marked as a guest. */
private class LineDetail(val text: String, val isGuest: Boolean = false)

/** What a line says: the text, the names it mentions after the actor and its icon. Same kind of event, same icon. */
private class ActivityLine(val message: StringResource, val icon: ImageVector, val details: List<LineDetail> = emptyList())

private fun ActivityEntry.line(members: List<GroupMember>, settlements: Map<String, Settlement>): ActivityLine {
    val named = detail?.takeIf { it.isNotBlank() }
    fun withName(plain: StringResource, namedMessage: StringResource, icon: ImageVector) =
        if (named != null) ActivityLine(namedMessage, icon, listOf(LineDetail(named))) else ActivityLine(plain, icon)

    return when (entityType to action) {
        ActivityEntity.GROUP to ActivityAction.CREATE -> ActivityLine(Res.string.activity_group_create, Icons.Default.Groups)
        ActivityEntity.GROUP to ActivityAction.UPDATE -> ActivityLine(Res.string.activity_group_update, Icons.Default.Edit)
        ActivityEntity.MEMBER to ActivityAction.CREATE -> {
            val isGuest = members.firstOrNull { it.id == entityId }?.isGhost == true
            if (named != null) ActivityLine(Res.string.activity_member_create_named, Icons.Default.PersonAdd, listOf(LineDetail(named, isGuest)))
            else ActivityLine(Res.string.activity_member_create, Icons.Default.PersonAdd)
        }
        ActivityEntity.MEMBER to ActivityAction.DELETE ->
            withName(Res.string.activity_member_delete, Res.string.activity_member_delete_named, Icons.Default.PersonRemove)
        ActivityEntity.MEMBER to ActivityAction.JOIN -> ActivityLine(Res.string.activity_member_join, Icons.AutoMirrored.Filled.Login)
        ActivityEntity.MEMBER to ActivityAction.LEAVE -> ActivityLine(Res.string.activity_member_leave, Icons.AutoMirrored.Filled.Logout)
        ActivityEntity.EXPENSE to ActivityAction.CREATE ->
            withName(Res.string.activity_expense_create, Res.string.activity_expense_create_named, Icons.Default.Receipt)
        ActivityEntity.EXPENSE to ActivityAction.UPDATE ->
            withName(Res.string.activity_expense_update, Res.string.activity_expense_update_named, Icons.Default.Edit)
        ActivityEntity.EXPENSE to ActivityAction.DELETE ->
            withName(Res.string.activity_expense_delete, Res.string.activity_expense_delete_named, Icons.Default.Delete)
        ActivityEntity.EXPENSE to ActivityAction.RESTORE ->
            withName(Res.string.activity_expense_restore, Res.string.activity_expense_restore_named, Icons.Default.RestoreFromTrash)
        ActivityEntity.RECEIPT to ActivityAction.CREATE ->
            withName(Res.string.activity_receipt_create, Res.string.activity_receipt_create_named, Icons.Default.AddPhotoAlternate)
        ActivityEntity.RECEIPT to ActivityAction.UPDATE ->
            withName(Res.string.activity_receipt_update, Res.string.activity_receipt_update_named, Icons.Default.Edit)
        ActivityEntity.RECEIPT to ActivityAction.DELETE ->
            withName(Res.string.activity_receipt_delete, Res.string.activity_receipt_delete_named, Icons.Default.HideImage)
        ActivityEntity.SETTLEMENT to ActivityAction.CREATE -> paymentLine(members, settlements)
        ActivityEntity.SETTLEMENT to ActivityAction.UPDATE ->
            betweenTwo(members, settlements, Res.string.activity_payment_changed, Res.string.activity_settlement_update, Icons.Default.Edit)
        ActivityEntity.SETTLEMENT to ActivityAction.CONFIRM ->
            betweenTwo(members, settlements, Res.string.activity_payment_confirmed, Res.string.activity_settlement_confirm, Icons.Default.TaskAlt)
        ActivityEntity.SETTLEMENT to ActivityAction.DELETE ->
            betweenTwo(members, settlements, Res.string.activity_payment_undone, Res.string.activity_settlement_delete, Icons.Default.Delete)
        else -> ActivityLine(Res.string.activity_unknown, Icons.Default.Edit)
    }
}

// A server from before 1.1.0 does not send it: then only the payments that are still there are known
private fun ActivityEntry.paymentIn(settlements: Map<String, Settlement>): ActivityPayment? =
    payment ?: settlements[entityId]?.let { ActivityPayment(it.payerId, it.receiverId, it.amountCents, it.method) }

// What somebody did with a payment of one person to another
private fun ActivityEntry.betweenTwo(
    members: List<GroupMember>, settlements: Map<String, Settlement>, message: StringResource, fallback: StringResource, icon: ImageVector
): ActivityLine {
    val payment = paymentIn(settlements)
    val payer = members.firstOrNull { it.id == payment?.payerId } ?: return ActivityLine(fallback, icon)
    val receiver = members.firstOrNull { it.id == payment?.receiverId } ?: return ActivityLine(fallback, icon)
    return ActivityLine(message, icon, listOf(LineDetail(payer.displayName, payer.isGhost), LineDetail(receiver.displayName, receiver.isGhost)))
}

// Who paid whom, while the payment is still known; otherwise it only says that a payment was registered
private fun ActivityEntry.paymentLine(members: List<GroupMember>, settlements: Map<String, Settlement>): ActivityLine {
    val fallback = ActivityLine(Res.string.activity_settlement_create, Icons.Default.Payments)
    val settlement = paymentIn(settlements) ?: return fallback
    val byId = members.associateBy { it.id }
    val payer = byId[settlement.payerId] ?: return fallback
    val receiver = byId[settlement.receiverId] ?: return fallback
    val waived = settlement.method == SettlementMethod.WAIVED
    val actorIsPayer = payer.userId == actorUserId
    val actorIsReceiver = receiver.userId == actorUserId

    val (message, others) = when {
        waived && actorIsReceiver -> Res.string.activity_payment_waived to listOf(payer)
        waived -> Res.string.activity_payment_waived_for to listOf(receiver, payer)
        actorIsPayer -> Res.string.activity_payment_paid to listOf(receiver)
        actorIsReceiver -> Res.string.activity_payment_received to listOf(payer)
        else -> Res.string.activity_payment_registered to listOf(payer, receiver)
    }
    return ActivityLine(
        message = message,
        icon = if (waived) Icons.Default.MoneyOff else Icons.Default.Payments,
        details = others.map { LineDetail(it.displayName, it.isGhost) }
    )
}
