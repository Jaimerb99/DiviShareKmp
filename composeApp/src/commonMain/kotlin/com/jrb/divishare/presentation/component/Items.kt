package com.jrb.divishare.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.Hyphens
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
import com.jrb.divishare.utils.asWrittenHere
import com.jrb.divishare.utils.thumbnailUrl
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.amount_label
import divishare.composeapp.generated.resources.contact_account_label
import divishare.composeapp.generated.resources.contact_selected_desc
import divishare.composeapp.generated.resources.contact_unselected_desc
import divishare.composeapp.generated.resources.delete_expense
import divishare.composeapp.generated.resources.expense_name_hint
import divishare.composeapp.generated.resources.expense_name_label
import divishare.composeapp.generated.resources.ic_add_contact
import divishare.composeapp.generated.resources.ic_arrow
import divishare.composeapp.generated.resources.ic_checkbox_checked
import divishare.composeapp.generated.resources.ic_checkbox_unchecked
import divishare.composeapp.generated.resources.ic_delete
import divishare.composeapp.generated.resources.ic_users
import divishare.composeapp.generated.resources.remove_participant_desc
import divishare.composeapp.generated.resources.save_expense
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
internal fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    editable: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium,
    name: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    val textColor = if (editable) scheme.onSurface else scheme.onSurfaceVariant

    val field = rememberFieldValue(value.asWrittenHere())

    BasicTextField(
        value = field.value,
        onValueChange = { field.edit(it, onValueChange) },
        readOnly = !editable,
        singleLine = true,
        textStyle = textStyle.copy(color = textColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(textColor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
            .fieldName(name)
            .background(
                color = if (editable) scheme.surface else scheme.onPrimaryContainer.copy(alpha = 0.08f),
                shape = NumberFieldShape
            )
            .border(1.dp, if (editable) scheme.outlineVariant else Color.Transparent, NumberFieldShape)
            .padding(vertical = DiviShareDimens.SpacingExtraSmall),
        // In the middle however tall the field is
        decorationBox = { field -> Box(contentAlignment = Alignment.Center, propagateMinConstraints = true) { Box(contentAlignment = Alignment.Center) { field() } } }
    )
}

@Composable
private fun NumberWithUnit(
    value: String,
    onValueChange: (String) -> Unit,
    fieldWidth: Dp,
    unit: String,
    editable: Boolean,
    name: String,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        NumberField(
            value = value,
            onValueChange = onValueChange,
            editable = editable,
            modifier = Modifier
                .width(fieldWidth.withLetters)
                .heightIn(min = 28.dp),
            name = "$name, $unit"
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
    onProjectClick: () -> Unit,
    // What the person owes or is owed there
    detail: String? = null,
    // Quieter, for the ones beside the group that is open
    isDimmed: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        onClick = onProjectClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = if (isDimmed) scheme.primaryContainer else scheme.primary,
        contentColor = if (isDimmed) scheme.onPrimaryContainer else scheme.onPrimary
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DiviShareDimens.SpacingMedium)
            ) {
                Text(
                    text = projectName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (detail != null) Text(text = detail, style = MaterialTheme.typography.bodyMedium)
            }
            // Only an ornament: with large letters its room is for the name
            if (LocalDensity.current.fontScale <= LARGE_LETTERS) Icon(painter = painterResource(Res.drawable.ic_arrow), contentDescription = null)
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
        modifier = modifier.heightIn(min = 110.dp),
        shape = CardShape,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        border = BorderStroke(1.5.dp, scheme.primary)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = DiviShareDimens.SpacingMedium, horizontal = DiviShareDimens.SpacingExtraSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(DiviShareDimens.SpacingSmall))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(hyphens = Hyphens.Auto),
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
    val content = MaterialTheme.colorScheme.onSurface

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
        IconButton(onClick = { onRemove(profile) }, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Outlined.PersonRemove,
                contentDescription = stringResource(Res.string.remove_participant_desc),
                tint = content,
                modifier = Modifier.size(24.dp)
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

private val RowBesideNameWidth = 290.dp

@Composable
private fun ExpenseRow(
    title: String,
    icon: ImageVector,
    iconDescription: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    detail: String? = null,
    amount: String? = null,
    leading: ImageVector? = null,
    underAmount: String? = null
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = CardShape,
        color = container,
        contentColor = content
    ) {
        BoxWithConstraints {
            // With large letters on a narrow screen the amount goes under the name, which was left with no room
            val isNarrow = maxWidth / LocalDensity.current.fontScale < RowBesideNameWidth
            Row(
                modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingLarge, vertical = DiviShareDimens.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
            ) {
                if (leading != null) {
                    Icon(imageVector = leading, contentDescription = null, modifier = Modifier.padding(end = DiviShareDimens.SpacingSmall).size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (detail != null) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isNarrow && amount != null) RowAmount(amount, underAmount, Alignment.Start)
                }
                if (!isNarrow && amount != null) RowAmount(amount, underAmount, Alignment.End)
                Icon(imageVector = icon, contentDescription = iconDescription, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun RowAmount(amount: String, under: String?, alignment: Alignment.Horizontal) {
    Column(horizontalAlignment = alignment) {
        Text(text = amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (under != null) Text(text = under, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ExpenseItem(
    expenseName: String,
    onClick: () -> Unit,
    syncState: SyncState = SyncState.SYNCED,
    amount: String? = null,
    // Who paid it and when
    detail: String? = null,
    // What it went on
    category: ImageVector? = null,
    // What falls to whoever is looking
    share: String? = null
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
        onClick = onClick,
        detail = detail,
        amount = amount,
        leading = category,
        underAmount = share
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
    placeholder: String = stringResource(Res.string.expense_name_hint),
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        FieldLabel(stringResource(Res.string.expense_name_label))
        val field = rememberFieldValue(value)
        val focusManager = LocalFocusManager.current
        val name = stringResource(Res.string.expense_name_label)
        BasicTextField(
            value = field.value,
            onValueChange = { field.edit(it, onValueChange) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            // The amount comes next
            keyboardActions = KeyboardActions(onNext = { focusManager.moveOnOrClear() }),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = scheme.onPrimaryContainer,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(scheme.onPrimaryContainer),
            modifier = modifier
                .fillMaxWidth()
                .fieldName(name)
                .heightIn(min = 56.dp)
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

/** The amount, in large: it is what matters most of an expense. */
@Composable
fun AmountInputBlock(
    amount: String,
    onAmountChange: (String) -> Unit,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val name = stringResource(Res.string.amount_label)
    val field = rememberFieldValue(amount.asWrittenHere())
    val focus = remember { FocusRequester() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        FieldLabel(name)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmallShape)
                .background(scheme.primaryContainer)
                // All of it takes to the number, not only where it is written
                .pointerInput(Unit) { detectTapGestures { focus.requestFocus() } }
                .padding(horizontal = DiviShareDimens.SpacingMedium, vertical = DiviShareDimens.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = field.value,
                onValueChange = { field.edit(it, onAmountChange) },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = scheme.onPrimaryContainer, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(scheme.onPrimaryContainer),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f).fieldName(name).focusRequester(focus),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (amount.isEmpty()) {
                            Text(
                                text = "0.00".asWrittenHere(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimaryContainer.copy(alpha = 0.4f)
                            )
                        }
                        inner()
                    }
                }
            )
            Text(text = currencySymbol, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = scheme.onPrimaryContainer)
        }
    }
}

private val ShareBesideNameWidth = 260.dp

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
    onAmountChange: (String) -> Unit,
    // False when who is in it is decided somewhere else
    canToggle: Boolean = true,
    avatar: (@Composable () -> Unit)? = null
) {
    val content = MaterialTheme.colorScheme.onSurface
    val rowAlpha = if (isSelected) 1f else 0.5f
    val fieldsAreEditable = isSelected && !isShareEquallyActive

    val person: @Composable (Modifier) -> Unit = { modifier ->
        Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isSelected, onCheckedChange = null, enabled = canToggle, modifier = Modifier.padding(end = 12.dp))
            avatar?.invoke()
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
    val share: @Composable () -> Unit = {
        // What cannot be written is only read: a box would invite to touch it
        if (!fieldsAreEditable) {
            Column(horizontalAlignment = Alignment.End) {
                if (isSelected && amount.isNotEmpty()) {
                    Text("${amount.asWrittenHere()} $currencySymbol", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = content)
                    Text("${percentage.asWrittenHere()} %", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberWithUnit(percentage, onPercentageChange, fieldWidth = 45.dp, unit = "%", editable = true, name = name)
            NumberWithUnit(amount, onAmountChange, fieldWidth = 60.dp, unit = currencySymbol, editable = true, name = name)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            // Clipped so the ripple follows the rounded panel instead of showing as a square
            .clip(SmallShape)
            .toggleable(value = isSelected, role = Role.Checkbox, enabled = canToggle, onValueChange = { onToggleSelection() })
            .heightIn(min = 56.dp)
            .padding(vertical = DiviShareDimens.SpacingSmall)
            .alpha(rowAlpha),
        contentAlignment = Alignment.CenterStart
    ) {
        if (maxWidth >= ShareBesideNameWidth * LocalDensity.current.fontScale) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                person(Modifier.weight(1f))
                share()
            }
        } else {
            // In a narrow screen or with large letters there is no room left for the name: the share goes under it
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraSmall)) {
                person(Modifier.fillMaxWidth())
                share()
            }
        }
    }
}

/** Saves what has been written; [onDelete] is null while there is nothing to delete yet. */
@Composable
fun ExpenseActionButtons(isSaving: Boolean, onConfirm: () -> Unit, onDelete: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
    ) {
        if (onDelete != null) {
            Surface(
                onClick = onDelete,
                modifier = Modifier.size(DiviShareDimens.ButtonHeight),
                shape = SmallShape,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(Res.drawable.ic_delete), contentDescription = stringResource(Res.string.delete_expense), modifier = Modifier.size(24.dp))
                }
            }
        }
        TextButtonBox(text = stringResource(Res.string.save_expense), enabled = !isSaving, onClick = onConfirm, modifier = Modifier.weight(1f))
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
        ExpenseItem(expenseName = "Drinks", onClick = {})
        ExpenseItem(expenseName = "Dinner", onClick = {})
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
        }
        TonalPanel {
            ParticipantExpenseRow("Madison (You)", true, true, "", "", "€", {}, {}, {})
            HorizontalDivider(color = DiviShareTheme.colors.divider)
            ParticipantExpenseRow("Alexis P.", true, true, "", "", "€", {}, {}, {})
        }
        ExpenseActionButtons(isSaving = false, onConfirm = {}, onDelete = {})
    }
}

@Preview(showBackground = true, name = "4. Expense - shared equally")
@Composable
private fun ExpenseSharedEquallyPreview() {
    PreviewSurface {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)) {
            AmountInputBlock(amount = "10", onAmountChange = {}, currencySymbol = "€", modifier = Modifier.weight(1f))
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