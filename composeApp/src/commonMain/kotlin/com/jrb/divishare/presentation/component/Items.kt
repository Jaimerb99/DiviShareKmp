package com.jrb.divishare.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.ContactMatch
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.SyncState
import com.jrb.divishare.presentation.screens.newproject.SelectableContact
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.amount_label
import divishare.composeapp.generated.resources.cancel
import divishare.composeapp.generated.resources.confirm_desc
import divishare.composeapp.generated.resources.contact_account_label
import divishare.composeapp.generated.resources.contact_selected_desc
import divishare.composeapp.generated.resources.contact_unselected_desc
import divishare.composeapp.generated.resources.create_new_desc
import divishare.composeapp.generated.resources.delete_desc
import divishare.composeapp.generated.resources.expense_name_label
import divishare.composeapp.generated.resources.ic_add_contact
import divishare.composeapp.generated.resources.ic_arrow
import divishare.composeapp.generated.resources.ic_balance_split
import divishare.composeapp.generated.resources.ic_cancel
import divishare.composeapp.generated.resources.ic_checkbox_checked
import divishare.composeapp.generated.resources.ic_checkbox_unchecked
import divishare.composeapp.generated.resources.ic_delete
import divishare.composeapp.generated.resources.ic_ok_accept
import divishare.composeapp.generated.resources.ic_users
import divishare.composeapp.generated.resources.remove_participant_desc
import divishare.composeapp.generated.resources.share_equally
import divishare.composeapp.generated.resources.sync_failed_desc
import divishare.composeapp.generated.resources.sync_pending_desc
import divishare.composeapp.generated.resources.view_details_desc
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val CardShape = RoundedCornerShape(DiviShareDimens.CornerRadius)
private val SmallShape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)
private val NumberFieldShape = RoundedCornerShape(8.dp)

// =========================================================================
// Shared building blocks
// =========================================================================

@Composable
fun TonalPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(modifier = Modifier.padding(DiviShareDimens.SpacingMedium), content = content)
    }
}

@Composable
private fun AvatarPlaceholder(
    size: Dp,
    color: Color = LocalContentColor.current.copy(alpha = 0.25f)
) {
    Box(
        modifier = Modifier
            .size(size)
            .background(color, CircleShape)
    )
}

@Composable
private fun SelectionCheckbox(
    isSelected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Icon(
        painter = painterResource(
            if (isSelected) Res.drawable.ic_checkbox_checked else Res.drawable.ic_checkbox_unchecked
        ),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    editable: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium
) {
    val scheme = MaterialTheme.colorScheme
    val textColor = if (editable) scheme.onSurface else scheme.onSurfaceVariant

    val field = rememberFieldValue(value)

    BasicTextField(
        value = field.value,
        onValueChange = { field.edit(it, onValueChange) },
        readOnly = !editable,
        singleLine = true,
        textStyle = textStyle.copy(color = textColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(textColor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
            .background(
                color = if (editable) scheme.surface else scheme.onPrimaryContainer.copy(alpha = 0.08f),
                shape = NumberFieldShape
            )
            .padding(vertical = DiviShareDimens.SpacingExtraSmall)
    )
}

@Composable
private fun NumberWithUnit(
    value: String,
    onValueChange: (String) -> Unit,
    fieldWidth: Dp,
    unit: String,
    editable: Boolean,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        NumberField(
            value = value,
            onValueChange = onValueChange,
            editable = editable,
            modifier = Modifier
                .width(fieldWidth)
                .height(28.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = unit, style = MaterialTheme.typography.labelMedium)
    }
}

// =========================================================================
// Home
// =========================================================================

@Composable
fun ProjectItem(
    projectName: String,
    icon: DrawableResource,
    onProjectClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        onClick = onProjectClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = scheme.primary,
        contentColor = scheme.onPrimary
    ) {
        Row(
            modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(55.dp),
                shape = SmallShape,
                color = scheme.background
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier
                        .padding(DiviShareDimens.SpacingSmall)
                        .fillMaxSize()
                )
            }
            Text(
                text = projectName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DiviShareDimens.SpacingMedium)
            )
            Icon(painter = painterResource(Res.drawable.ic_arrow), contentDescription = null)
        }
    }
}

@Composable
private fun EmptyScreenText(
    title: String,
    description: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EmptyScreen(
    title: String,
    image: DrawableResource,
    description: String? = null
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DiviShareDimens.SpacingExtraLarge, vertical = DiviShareDimens.SpacingLarge),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge)
            ) {
                Image(
                    painter = rememberIllustrationPainter(image),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                EmptyScreenText(title = title, description = description, modifier = Modifier.weight(1.2f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Image(
                    painter = rememberIllustrationPainter(image),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.weight(1.5f))
                EmptyScreenText(
                    title = title,
                    description = description,
                    modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingExtraLarge)
                )
                Spacer(modifier = Modifier.weight(2f))
            }
        }
    }
}

// =========================================================================
// New project
// =========================================================================

@Composable
fun ParticipantActionBox(
    label: String,
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = modifier.height(110.dp),
        shape = CardShape,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        border = BorderStroke(1.5.dp, scheme.primary)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

private const val PARTICIPANT_AVATAR_PX = 96

@Composable
fun ParticipantRowWhite(
    profile: Profile,
    onRemove: (Profile) -> Unit
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiviShareDimens.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(
            name = profile.name,
            colorKey = profile.id,
            size = 36.dp,
            photo = profile.avatarUrl?.let { thumbnailUrl(it, PARTICIPANT_AVATAR_PX) }
        )
        Text(
            text = profile.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = content,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        )
        IconButton(onClick = { onRemove(profile) }, modifier = Modifier.size(24.dp)) {
            Icon(
                imageVector = Icons.Outlined.PersonRemove,
                contentDescription = stringResource(Res.string.remove_participant_desc),
                tint = content,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun ContactRow(item: SelectableContact, onClick: (SelectableContact) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val isSelected = item.isSelected
    val content = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface
    val match = item.match

    Surface(
        onClick = { onClick(item) },
        modifier = Modifier.fillMaxWidth(),
        shape = SmallShape,
        color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = content,
        border = if (isSelected) BorderStroke(1.5.dp, scheme.primary) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                name = match.accountName,
                colorKey = match.userId,
                size = 40.dp,
                photo = match.avatarUrl?.let { thumbnailUrl(it, PARTICIPANT_AVATAR_PX) }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = match.contactName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (match.accountName != match.contactName) {
                    Text(
                        text = stringResource(Res.string.contact_account_label, match.accountName),
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.7f)
                    )
                }
            }
            SelectionCheckbox(
                isSelected = isSelected,
                tint = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
                contentDescription = stringResource(
                    if (isSelected) Res.string.contact_selected_desc else Res.string.contact_unselected_desc
                ),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// =========================================================================
// Project
// =========================================================================

@Composable
fun ProjectBadge(title: String) {
    Surface(
        shape = SmallShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = DiviShareDimens.SpacingLarge,
                vertical = DiviShareDimens.SpacingSmall
            )
        )
    }
}

@Composable
private fun ExpenseRow(
    title: String,
    icon: ImageVector,
    iconDescription: String,
    container: Color,
    content: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = CardShape,
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingLarge),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Icon(imageVector = icon, contentDescription = iconDescription, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun ExpenseActionItem(
    title: String,
    onClick: () -> Unit
) {
    ExpenseRow(
        title = title,
        icon = Icons.Default.Add,
        iconDescription = stringResource(Res.string.create_new_desc),
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
        onClick = onClick
    )
}

@Composable
fun ExpenseItem(
    expenseName: String,
    onClick: () -> Unit,
    syncState: SyncState = SyncState.SYNCED
) {
    ExpenseRow(
        title = expenseName,
        // An expense the server does not have yet shows it where the arrow would be
        icon = when (syncState) {
            SyncState.SYNCED -> Icons.AutoMirrored.Filled.KeyboardArrowRight
            SyncState.PENDING -> Icons.Default.Sync
            SyncState.FAILED -> Icons.Default.Warning
        },
        iconDescription = stringResource(
            when (syncState) {
                SyncState.SYNCED -> Res.string.view_details_desc
                SyncState.PENDING -> Res.string.sync_pending_desc
                SyncState.FAILED -> Res.string.sync_failed_desc
            }
        ),
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
        onClick = onClick
    )
}

@Composable
fun UsersSectionHeader(title: String, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_users),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primary,
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingSmall)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = primary.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun UserCard(profile: Profile) {
    Surface(
        modifier = Modifier
            .width(120.dp)
            .height(110.dp),
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AvatarPlaceholder(size = 30.dp)
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Text(
                text = profile.name.replace(" ", "\n"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =========================================================================
// Expense
// =========================================================================

@Composable
fun ExpenseNameField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = stringResource(Res.string.expense_name_label)
) {
    val scheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(
            text = stringResource(Res.string.expense_name_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onBackground
        )
        val field = rememberFieldValue(value)
        val focusManager = LocalFocusManager.current
        BasicTextField(
            value = field.value,
            onValueChange = { field.edit(it, onValueChange) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = scheme.onPrimaryContainer,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(scheme.onPrimaryContainer),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(scheme.primaryContainer, SmallShape)
                .padding(horizontal = DiviShareDimens.SpacingMedium),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.6f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
fun AmountInputBlock(
    amount: String,
    onAmountChange: (String) -> Unit,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(72.dp),
        shape = SmallShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(Res.string.amount_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall, Alignment.CenterHorizontally)
            ) {
                NumberField(
                    value = amount,
                    onValueChange = onAmountChange,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .width(70.dp)
                        .height(32.dp)
                )
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ShareEquallyButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = SmallShape,
        color = if (isActive) scheme.primaryContainer else scheme.surfaceContainerHighest,
        contentColor = if (isActive) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(Res.string.share_equally),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Icon(
                painter = painterResource(Res.drawable.ic_balance_split),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun ParticipantExpenseRow(
    name: String,
    isSelected: Boolean,
    isShareEquallyActive: Boolean,
    percentage: String,
    amount: String,
    currencySymbol: String,
    onToggleSelection: () -> Unit,
    onPercentageChange: (String) -> Unit,
    onAmountChange: (String) -> Unit
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val rowAlpha = if (isSelected) 1f else 0.5f
    val fieldsAreEditable = isSelected && !isShareEquallyActive

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Clipped so the ripple follows the rounded panel instead of showing as a square
            .clip(SmallShape)
            .clickable(onClick = onToggleSelection)
            .padding(vertical = DiviShareDimens.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SelectionCheckbox(
            isSelected = isSelected,
            tint = content,
            modifier = Modifier
                .size(20.dp)
                .alpha(rowAlpha)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .alpha(rowAlpha)
        )
        NumberWithUnit(
            value = percentage,
            onValueChange = onPercentageChange,
            fieldWidth = 45.dp,
            unit = "%",
            editable = fieldsAreEditable,
            modifier = Modifier.alpha(rowAlpha)
        )
        Spacer(modifier = Modifier.width(12.dp))
        NumberWithUnit(
            value = amount,
            onValueChange = onAmountChange,
            fieldWidth = 60.dp,
            unit = currencySymbol,
            editable = fieldsAreEditable,
            modifier = Modifier.alpha(rowAlpha)
        )
    }
}

@Composable
private fun ExpenseActionButton(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(64.dp),
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun ExpenseActionButtons(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ExpenseActionButton(Res.drawable.ic_ok_accept, stringResource(Res.string.confirm_desc), onConfirm)
        ExpenseActionButton(Res.drawable.ic_cancel, stringResource(Res.string.cancel), onCancel)
        ExpenseActionButton(Res.drawable.ic_delete, stringResource(Res.string.delete_desc), onDelete)
    }
}

// =========================================================================
// Previews
// =========================================================================

@Preview(showBackground = true, name = "1. Main components")
@Composable
private fun CommonComponentsPreview() {
    PreviewSurface {
        ProjectItem(projectName = "Bar meeting", icon = Res.drawable.ic_add_contact, onProjectClick = {})
        ParticipantActionBox(label = "Add\nManually", icon = Res.drawable.ic_add_contact, modifier = Modifier.width(150.dp)) {}
        ContactRow(item = SelectableContact(ContactMatch("1", "Laura García", "Laura", null), isSelected = true), onClick = {})
        ContactRow(item = SelectableContact(ContactMatch("2", "Pablo Ruiz", "Pablo Ruiz", null), isSelected = false), onClick = {})
        TonalPanel {
            ParticipantRowWhite(profile = Profile(id = "3", name = "Madison Smith"), onRemove = {})
        }
    }
}

@Preview(showBackground = true, name = "2. Project dashboard")
@Composable
private fun ProjectDashboardPreview() {
    PreviewSurface {
        ProjectBadge(title = "Bar meeting")
        ExpenseItem(expenseName = "Drinks", onClick = {})
        ExpenseItem(expenseName = "Dinner", onClick = {})
        ExpenseActionItem(title = "Create New", onClick = {})
        UsersSectionHeader(title = "Users")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(3) { UserCard(Profile(id = it.toString(), name = "Madison Smith")) }
        }
    }
}

@Preview(showBackground = true, name = "3. Expense - empty")
@Composable
private fun ExpenseEmptyStatePreview() {
    PreviewSurface {
        ExpenseNameField(value = "", onValueChange = {})
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
            AmountInputBlock(amount = "", onAmountChange = {}, currencySymbol = "€", modifier = Modifier.weight(1f))
            ShareEquallyButton(isActive = true, onClick = {}, modifier = Modifier.weight(1f))
        }
        TonalPanel {
            ParticipantExpenseRow("Madison (You)", true, true, "", "", "€", {}, {}, {})
            HorizontalDivider(color = DiviShareTheme.colors.divider)
            ParticipantExpenseRow("Alexis P.", true, true, "", "", "€", {}, {}, {})
        }
        ExpenseActionButtons(onConfirm = {}, onCancel = {}, onDelete = {})
    }
}

@Preview(showBackground = true, name = "4. Expense - shared equally")
@Composable
private fun ExpenseSharedEquallyPreview() {
    PreviewSurface {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
            AmountInputBlock(amount = "10", onAmountChange = {}, currencySymbol = "€", modifier = Modifier.weight(1f))
            ShareEquallyButton(isActive = true, onClick = {}, modifier = Modifier.weight(1f))
        }
        TonalPanel {
            ParticipantExpenseRow("Madison (You)", true, true, "50", "5.00", "€", {}, {}, {})
            HorizontalDivider(color = DiviShareTheme.colors.divider)
            ParticipantExpenseRow("Alexis P.", true, true, "50", "5.00", "€", {}, {}, {})
        }
    }
}

@Preview(showBackground = true, name = "5. Expense - custom split")
@Composable
private fun ExpenseCustomSplitPreview() {
    PreviewSurface {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
            AmountInputBlock(amount = "10", onAmountChange = {}, currencySymbol = "€", modifier = Modifier.weight(1f))
            ShareEquallyButton(isActive = false, onClick = {}, modifier = Modifier.weight(1f))
        }
        TonalPanel {
            ParticipantExpenseRow("Madison (You)", true, false, "35", "3.50", "€", {}, {}, {})
            HorizontalDivider(color = DiviShareTheme.colors.divider)
            ParticipantExpenseRow("Alexis P.", false, false, "", "", "€", {}, {}, {})
            HorizontalDivider(color = DiviShareTheme.colors.divider)
            ParticipantExpenseRow("Bea S.", true, false, "40", "4.00", "€", {}, {}, {})
        }
    }
}