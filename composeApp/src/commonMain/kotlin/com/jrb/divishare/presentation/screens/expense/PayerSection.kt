package com.jrb.divishare.presentation.screens.expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.presentation.component.FieldLabel
import com.jrb.divishare.presentation.component.NumberField
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.component.withLetters
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.formatCents
import com.jrb.divishare.utils.formatMoney
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.payer_one
import divishare.composeapp.generated.resources.payer_several
import divishare.composeapp.generated.resources.payer_title
import divishare.composeapp.generated.resources.payers_left
import divishare.composeapp.generated.resources.payers_over
import divishare.composeapp.generated.resources.payers_title
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

private val PayerAvatarSize = 32.dp
private val PayerNameMaxWidth = 160.dp
private const val PAYER_AVATAR_PX = 96

/** Who has put the money in: one person, or several with what each one paid. */
@Composable
internal fun PayerSection(state: ExpenseUiState, onIntent: (ExpenseUiIntent) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(stringResource(if (state.hasSeveralPayers) Res.string.payers_title else Res.string.payer_title), Modifier.weight(1f))
            if (state.participants.size > 1) {
                TextButton(onClick = { onIntent(ExpenseUiIntent.ToggleSeveralPayers) }) {
                    Text(stringResource(if (state.hasSeveralPayers) Res.string.payer_one else Res.string.payer_several))
                }
            }
        }
        // All of them in sight, instead of in a row that has to be dragged to know who else there is
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            state.participants.forEach { (member) ->
                PayerPill(
                    member = member,
                    isSelected = if (state.hasSeveralPayers) member.id in state.payerIds else member.id == state.payerId,
                    onClick = { onIntent(ExpenseUiIntent.PayerChanged(member.id)) }
                )
            }
        }
        if (state.hasSeveralPayers) PayerAmounts(state, onIntent)
    }
}

// Whoever pays is filled with the colour of the app and has a tick; the others are only an outline
@Composable
private fun PayerPill(member: GroupMember, isSelected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) scheme.primary else Color.Transparent,
        contentColor = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, scheme.outline)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(start = DiviShareDimens.SpacingSmall, end = DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            if (isSelected) {
                Surface(shape = CircleShape, color = scheme.onPrimary, contentColor = scheme.primary, modifier = Modifier.size(PayerAvatarSize)) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.padding(6.dp))
                }
            } else {
                ProfileAvatar(name = member.displayName, colorKey = member.avatarKey, size = PayerAvatarSize, photo = member.avatarUrl?.let { thumbnailUrl(it, PAYER_AVATAR_PX) })
            }
            Text(
                text = member.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = PayerNameMaxWidth.withLetters)
            )
        }
    }
}

@Composable
private fun PayerAmounts(state: ExpenseUiState, onIntent: (ExpenseUiIntent) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val amounts = state.payerCents
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.primaryContainer, MaterialTheme.shapes.medium)
            .padding(DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        state.participants.map { it.member }.filter { it.id in state.payerIds }.forEach { member ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                Text(
                    text = member.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                NumberField(
                    value = state.payerTyped[member.id] ?: amounts[member.id]?.takeIf { it > 0 }?.formatCents().orEmpty(),
                    onValueChange = { onIntent(ExpenseUiIntent.PayerAmountChanged(member.id, it)) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    name = "${member.displayName}, ${stringResource(Res.string.payers_title)}",
                    modifier = Modifier.width(110.dp.withLetters).heightIn(min = 36.dp)
                )
                Text(currencySymbol(state.currency), style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
            }
        }
        val left = state.leftToPay
        if (left != 0L) {
            Text(
                text = stringResource(if (left > 0) Res.string.payers_left else Res.string.payers_over, formatMoney(abs(left), state.currency)),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (left > 0) scheme.onPrimaryContainer else scheme.error,
                modifier = Modifier.align(Alignment.End).semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}
