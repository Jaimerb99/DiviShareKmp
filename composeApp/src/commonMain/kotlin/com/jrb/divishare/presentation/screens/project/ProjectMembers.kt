package com.jrb.divishare.presentation.screens.project

import androidx.compose.foundation.layout.Column
import divishare.composeapp.generated.resources.remove_member
import com.jrb.divishare.presentation.component.shake
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.presentation.component.ProfileAvatar
import com.jrb.divishare.presentation.component.bleedHorizontally
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.add_btn
import divishare.composeapp.generated.resources.ic_add_contact
import divishare.composeapp.generated.resources.ic_users
import divishare.composeapp.generated.resources.invite_people
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val CardSize = 92.dp
private val CardAvatarSize = 44.dp
private val HeaderIconSize = 22.dp
private const val LINE_ALPHA = 0.5f
private const val LEFT_MEMBER_ALPHA = 0.6f
internal const val PROJECT_AVATAR_THUMBNAIL_PX = 120

/** The people of the group, scrolling with the rest of the screen, with a last card to add somebody. */
@Composable
fun MembersSection(
    members: List<GroupMember>,
    showPreviousNames: Boolean,
    selectedMemberId: String?,
    shakeTrigger: Int,
    canRemoveMembers: Boolean,
    currentUserId: String?,
    onInvite: () -> Unit,
    onAddMember: () -> Unit,
    onMemberClick: (String) -> Unit,
    onRemoveMember: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        MembersHeader(onInvite = onInvite)
        // A mouse wheel only scrolls vertically and a mouse cannot drag a list, so the row also follows a horizontal drag
        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = DiviShareDimens.ScreenPadding),
            modifier = Modifier.bleedHorizontally(DiviShareDimens.ScreenPadding).draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta -> scope.launch { listState.scrollBy(-delta) } }
            ),
            horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
        ) {
            items(members, key = { it.id }) { member ->
                val isSelected = member.id == selectedMemberId
                MemberCard(
                    member = member,
                    showPreviousName = showPreviousNames,
                    isSelected = isSelected,
                    shakeTrigger = if (isSelected) shakeTrigger else 0,
                    onClick = if (canRemoveMembers && member.userId != currentUserId && !member.hasLeft) {
                        { onMemberClick(member.id) }
                    } else null,
                    onRemove = onRemoveMember
                )
            }
            item { AddMemberCard(onClick = onAddMember) }
        }
    }
}

// Same size as a member, outlined instead of filled
@Composable
private fun AddMemberCard(onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = Modifier.size(CardSize),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall),
        color = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = primary,
        border = BorderStroke(1.dp, primary.copy(alpha = LINE_ALPHA))
    ) {
        Column(
            modifier = Modifier.padding(DiviShareDimens.SpacingSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_add_contact),
                contentDescription = null,
                modifier = Modifier.size(CardAvatarSize)
            )
            Text(
                text = stringResource(Res.string.add_btn),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = DiviShareDimens.SpacingExtraSmall)
            )
        }
    }
}

// The icon, a line across and the invitation as an icon at the end
@Composable
private fun MembersHeader(onInvite: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_users),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(HeaderIconSize)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f).padding(horizontal = DiviShareDimens.SpacingSmall),
            color = primary.copy(alpha = LINE_ALPHA)
        )
        IconButton(onClick = onInvite) {
            Icon(
                imageVector = Icons.Default.Link,
                contentDescription = stringResource(Res.string.invite_people),
                tint = primary
            )
        }
    }
}

// Square and compact: the picture and the name; the previous name only when the setting asks for it
@Composable
private fun MemberCard(
    member: GroupMember,
    showPreviousName: Boolean,
    isSelected: Boolean,
    shakeTrigger: Int,
    onClick: (() -> Unit)?,
    onRemove: () -> Unit
) {
    val modifier = Modifier.size(CardSize).shake(shakeTrigger).alpha(if (member.hasLeft) LEFT_MEMBER_ALPHA else 1f)
    val shape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)
    val color = MaterialTheme.colorScheme.primaryContainer
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, contentColor = contentColor) {
            MemberCardContent(member, showPreviousName, isSelected, onRemove)
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, contentColor = contentColor) {
            MemberCardContent(member, showPreviousName, isSelected, onRemove)
        }
    }
}

@Composable
private fun MemberCardContent(member: GroupMember, showPreviousName: Boolean, isSelected: Boolean, onRemove: () -> Unit) {
    run {
        Column(
            modifier = Modifier.padding(DiviShareDimens.SpacingSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isSelected) {
                // The cross takes the place of the picture
                Surface(
                    onClick = onRemove,
                    modifier = Modifier.size(CardAvatarSize),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.remove_member),
                            modifier = Modifier.size(HeaderIconSize)
                        )
                    }
                }
            } else {
                ProfileAvatar(
                    name = member.displayName,
                    colorKey = member.avatarKey,
                    size = CardAvatarSize,
                    photo = member.avatarUrl?.let { thumbnailUrl(it, PROJECT_AVATAR_THUMBNAIL_PX) }
                )
            }
            Text(
                text = member.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = DiviShareDimens.SpacingExtraSmall)
            )
            member.previousName?.takeIf { showPreviousName }?.let { previous ->
                Text(
                    text = previous,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = PREVIOUS_NAME_ALPHA),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private const val PREVIOUS_NAME_ALPHA = 0.7f
