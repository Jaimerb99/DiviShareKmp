package com.jrb.divishare.presentation.screens.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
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
import com.jrb.divishare.presentation.component.avatarColorFor
import divishare.composeapp.generated.resources.ic_crown
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jrb.divishare.domain.model.ActivityAction
import com.jrb.divishare.domain.model.ActivityEntity
import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatMillisDateOnly
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_expense_create
import divishare.composeapp.generated.resources.activity_expense_delete
import divishare.composeapp.generated.resources.activity_expense_update
import divishare.composeapp.generated.resources.activity_group_create
import divishare.composeapp.generated.resources.activity_group_update
import divishare.composeapp.generated.resources.activity_member_create
import divishare.composeapp.generated.resources.activity_member_delete
import divishare.composeapp.generated.resources.activity_member_join
import divishare.composeapp.generated.resources.activity_member_leave
import divishare.composeapp.generated.resources.activity_settlement_create
import divishare.composeapp.generated.resources.activity_settlement_delete
import divishare.composeapp.generated.resources.activity_settlement_update
import divishare.composeapp.generated.resources.activity_unknown
import divishare.composeapp.generated.resources.activity_unknown_actor
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val CROWN_ID = "crown"
// How much of white is mixed into the avatar colors on a dark theme so the names stay readable
private const val DARK_NAME_LIGHTEN = 0.4f
private val ActionIconSize = 36.dp
private val CrownSize = 16.sp

/** One line of the log: what was done (icon and text), by whom (name in their color, crown for the creator) and when. */
@Composable
fun ActivityRow(entry: ActivityEntry, creatorId: String) {
    val actor = entry.actorName ?: stringResource(Res.string.activity_unknown_actor)
    val message = stringResource(entry.messageResource(), actor)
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
        ActionIcon(entry)
        Text(
            text = text,
            inlineContent = crown,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatMillisDateOnly(entry.createdAt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ActionIcon(entry: ActivityEntry) {
    val scheme = MaterialTheme.colorScheme
    val (container, tint) = when (entry.action) {
        ActivityAction.CREATE, ActivityAction.JOIN -> scheme.primaryContainer to scheme.onPrimaryContainer
        ActivityAction.DELETE -> scheme.errorContainer to scheme.onErrorContainer
        else -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier.size(ActionIconSize).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = entry.actionIcon(), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

private fun ActivityEntry.actionIcon(): ImageVector = when (action) {
    ActivityAction.CREATE -> Icons.Default.Add
    ActivityAction.UPDATE -> Icons.Default.Edit
    ActivityAction.DELETE -> Icons.Default.Delete
    ActivityAction.JOIN -> Icons.Default.PersonAdd
    ActivityAction.LEAVE -> Icons.AutoMirrored.Filled.Logout
    else -> Icons.Default.Edit
}

private fun ActivityEntry.messageResource(): StringResource = when (entityType to action) {
    ActivityEntity.GROUP to ActivityAction.CREATE -> Res.string.activity_group_create
    ActivityEntity.GROUP to ActivityAction.UPDATE -> Res.string.activity_group_update
    ActivityEntity.MEMBER to ActivityAction.CREATE -> Res.string.activity_member_create
    ActivityEntity.MEMBER to ActivityAction.DELETE -> Res.string.activity_member_delete
    ActivityEntity.MEMBER to ActivityAction.JOIN -> Res.string.activity_member_join
    ActivityEntity.MEMBER to ActivityAction.LEAVE -> Res.string.activity_member_leave
    ActivityEntity.EXPENSE to ActivityAction.CREATE -> Res.string.activity_expense_create
    ActivityEntity.EXPENSE to ActivityAction.UPDATE -> Res.string.activity_expense_update
    ActivityEntity.EXPENSE to ActivityAction.DELETE -> Res.string.activity_expense_delete
    ActivityEntity.SETTLEMENT to ActivityAction.CREATE -> Res.string.activity_settlement_create
    ActivityEntity.SETTLEMENT to ActivityAction.UPDATE -> Res.string.activity_settlement_update
    ActivityEntity.SETTLEMENT to ActivityAction.DELETE -> Res.string.activity_settlement_delete
    else -> Res.string.activity_unknown
}

