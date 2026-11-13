package com.jrb.divishare.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.presentation.screens.newproject.SelectableProfile
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview

// =========================================================================
// COMPONENTES DE LA PANTALLA PRINCIPAL (HOME)
// =========================================================================

@Composable
fun ProjectItem(
    projectName: String,
    icon: DrawableResource,
    onProjectClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DiviShareDimens.CornerRadius))
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onProjectClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                .size(55.dp)
        ) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxSize(),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
            )
        }

        Text(
            text = projectName,
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
        )

        Image(
            painter = painterResource(Res.drawable.ic_arrow),
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary)
        )
    }
}

@Composable
fun EmptyScreen(
    title: String,
    description: String,
    image: DrawableResource
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(image),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                Spacer(modifier = Modifier.width(32.dp))

                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Image(
                    painter = painterResource(image),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.weight(1.5f))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 40.dp)
                )
                Spacer(modifier = Modifier.weight(2f))
            }
        }
    }
}

@Composable
fun HeaderCard(
    title: String,
    icon: DrawableResource,
    backgroundColor: Color,
    contentColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(0.5f))
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(45.dp)
            )
            Spacer(modifier = Modifier.weight(1.5f))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(2f))
        }
    }
}

// =========================================================================
// COMPONENTS
// =========================================================================

@Composable
fun ParticipantActionBox(
    label: String,
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(110.dp)
            .border(1.5.dp, Color.White, RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                colorFilter = ColorFilter.tint(Color.White)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                textAlign = TextAlign.Center,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun ParticipantRowWhite(
    profile: Profile,
    onRemove: (Profile) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.3f))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = profile.name,
            modifier = Modifier.weight(1f),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        IconButton(
            onClick = { onRemove(profile) },
            modifier = Modifier.size(24.dp)
        ) {
            Image(
                imageVector = Icons.Outlined.PersonRemove,
                contentDescription = "Remove",
                modifier = Modifier.fillMaxSize(),
                colorFilter = ColorFilter.tint(Color.White)
            )
        }
    }
}

@Composable
fun ContactRow(item: SelectableProfile, onClick: (Profile) -> Unit) {
    val backgroundColor = if (item.isSelected) Color.White else Color.LightGray.copy(alpha = 0.4f)
    val borderColor = if (item.isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val textColor = if (item.isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(
                width = 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick(item.profile) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Gray)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.profile.name,
                fontWeight = FontWeight.Bold,
                color = textColor,
                fontSize = 15.sp
            )
            if (!item.profile.phone.isNullOrEmpty()) {
                Text(
                    text = item.profile.phone,
                    fontSize = 12.sp,
                    color = if (item.isSelected) textColor.copy(alpha = 0.7f) else Color.Gray
                )
            }
        }

        Image(
            painter = painterResource(
                if (item.isSelected) Res.drawable.ic_checkbox_checked
                else Res.drawable.ic_checkbox_unchecked
            ),
            contentDescription = if (item.isSelected) "Selected" else "Unselected",
            modifier = Modifier.size(24.dp)
        )
    }
}


@Composable
fun ProjectBadge(title: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            .padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun ExpenseActionItem(
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            .clickable { onClick() }
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Create New",
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun ExpenseItem(
    expenseName: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
            .clickable { onClick() }
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = expenseName,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "View Details",
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun UsersSectionHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_users),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun UserCard(profile: Profile) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .height(110.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            .padding(vertical = 12.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.LightGray)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = profile.name.replace(" ", "\n"),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ExpenseNameField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Expense Name"
) {
    Column {
        Text(
            text = "Expense Name",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                .padding(horizontal = 16.dp),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(text = placeholder, color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Amount", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            BasicTextField(
                value = amount,
                onValueChange = onAmountChange,
                textStyle = TextStyle(color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .width(70.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .padding(vertical = 4.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("€", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ShareEquallyButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Gris neutro para inactivo
    val bgColor = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color(0xFF9CA3AF)

    Row(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Share\nequally", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
        Icon(
            painter = painterResource(Res.drawable.ic_balance_split),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
fun ParticipantExpenseRow(
    name: String,
    isSelected: Boolean,
    isShareEquallyActive: Boolean,
    percentage: String,
    amount: String,
    onToggleSelection: () -> Unit,
    onPercentageChange: (String) -> Unit,
    onAmountChange: (String) -> Unit
) {
    val rowAlpha = if (isSelected) 1f else 0.5f
    val iconRes = if (isSelected) Res.drawable.ic_checkbox_checked else Res.drawable.ic_checkbox_unchecked

   val fieldsAreEditable = isSelected && !isShareEquallyActive

    val fieldBgColor = if (fieldsAreEditable) Color.White else Color.Black.copy(alpha = 0.15f)
    val fieldTextColor = if (fieldsAreEditable) Color.Black else Color.DarkGray

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onToggleSelection() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(20.dp).alpha(rowAlpha),
            colorFilter = ColorFilter.tint(Color.White)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = name,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f).alpha(rowAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Bloque del Porcentaje
        BasicTextField(
            value = percentage,
            onValueChange = onPercentageChange,
            textStyle = TextStyle(color = fieldTextColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            readOnly = !fieldsAreEditable,
            modifier = Modifier
                .width(45.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(fieldBgColor)
                .padding(vertical = 4.dp),
            singleLine = true
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("%", color = Color.White, fontSize = 13.sp, modifier = Modifier.alpha(rowAlpha))

        Spacer(modifier = Modifier.width(12.dp))

        // Bloque del Importe (€)
        BasicTextField(
            value = amount,
            onValueChange = onAmountChange,
            textStyle = TextStyle(color = fieldTextColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            readOnly = !fieldsAreEditable,
            modifier = Modifier
                .width(60.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(fieldBgColor)
                .padding(vertical = 4.dp),
            singleLine = true
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("€", color = Color.White, fontSize = 13.sp, modifier = Modifier.alpha(rowAlpha))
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
        val buttonModifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))

        Box(modifier = buttonModifier.clickable { onConfirm() }, contentAlignment = Alignment.Center) {
            Icon(painter = painterResource(Res.drawable.ic_ok_accept), contentDescription = "Confirm", tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Box(modifier = buttonModifier.clickable { onCancel() }, contentAlignment = Alignment.Center) {
            Icon(painter = painterResource(Res.drawable.ic_cancel), contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Box(modifier = buttonModifier.clickable { onDelete() }, contentAlignment = Alignment.Center) {
            Icon(painter = painterResource(Res.drawable.ic_delete), contentDescription = "Delete", tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}


// =========================================================================
// PREVIEWS
// =========================================================================

@Preview(showBackground = true, name = "1. Main Common Components")
@Composable
private fun CommonComponentsPreview() {
    DiviShareTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ParticipantActionBox(label = "Add\nManually", icon = Res.drawable.ic_add_contact, modifier = Modifier.width(150.dp)) {}
            ContactRow(item = SelectableProfile(Profile(id = "1", name = "Laura García", phone = "+34 600 123 456"), isSelected = true), onClick = {})
        }
    }
}

@Preview(showBackground = true, name = "2. Project Dashboard")
@Composable
private fun ProjectDashboardPreview() {
    DiviShareTheme {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ProjectBadge(title = "Bar meeting")
            ExpenseItem(expenseName = "Drinks", onClick = {})
            ExpenseItem(expenseName = "Diner", onClick = {})
            ExpenseActionItem(title = "Create New", onClick = {})

            Spacer(modifier = Modifier.height(16.dp))
            UsersSectionHeader(title = "Users")

            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(3) {
                    UserCard(Profile(id = it.toString(), name = "Madison Smith"))
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "3. Expense - State 1: Empty")
@Composable
private fun ExpenseEmptyStatePreview() {
    DiviShareTheme {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ExpenseNameField(value = "", onValueChange = {})
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AmountInputBlock(amount = "", onAmountChange = {}, modifier = Modifier.weight(1f))
                ShareEquallyButton(isActive = true, onClick = {}, modifier = Modifier.weight(1f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                ParticipantExpenseRow("Madison (You)", isSelected = true, isShareEquallyActive = true, "", "", {}, {}, {})
                HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))
                ParticipantExpenseRow("Alexis P.", isSelected = true, isShareEquallyActive = true, "", "", {}, {}, {})
                HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))
                ParticipantExpenseRow("Bea S.", isSelected = true, isShareEquallyActive = true, "", "", {}, {}, {})
            }
            Spacer(modifier = Modifier.height(16.dp))
            ExpenseActionButtons(onConfirm = {}, onCancel = {}, onDelete = {})
        }
    }
}

@Preview(showBackground = true, name = "4. Expense - State 2: Shared Equally")
@Composable
private fun ExpenseSharedEquallyPreview() {
    DiviShareTheme {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AmountInputBlock(amount = "10", onAmountChange = {}, modifier = Modifier.weight(1f))
                ShareEquallyButton(isActive = true, onClick = {}, modifier = Modifier.weight(1f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                ParticipantExpenseRow("Madison (You)", isSelected = true, isShareEquallyActive = true, "25", "2.50", {}, {}, {})
                HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))
                ParticipantExpenseRow("Alexis P.", isSelected = true, isShareEquallyActive = true, "25", "2.50", {}, {}, {})
            }
        }
    }
}

@Preview(showBackground = true, name = "5. Expense - State 3: Custom Split")
@Composable
private fun ExpenseCustomSplitPreview() {
    DiviShareTheme {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AmountInputBlock(amount = "10", onAmountChange = {}, modifier = Modifier.weight(1f))
                // Share Equally inactivo -> Botón gris oscuro
                ShareEquallyButton(isActive = false, onClick = {}, modifier = Modifier.weight(1f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                ParticipantExpenseRow("Madison (You)", isSelected = true, isShareEquallyActive = false, "35", "3.50", {}, {}, {})
                HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))

                ParticipantExpenseRow("Alexis P.", isSelected = false, isShareEquallyActive = false, "", "", {}, {}, {})
                HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.3f))

                ParticipantExpenseRow("Bea S.", isSelected = true, isShareEquallyActive = false, "40", "4.00", {}, {}, {})
            }
        }
    }
}