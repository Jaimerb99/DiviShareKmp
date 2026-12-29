package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.stepper_decrease
import divishare.composeapp.generated.resources.stepper_increase
import divishare.composeapp.generated.resources.value_unavailable
import org.jetbrains.compose.resources.stringResource

private val ButtonSize = 52.dp
private val FieldWidth = 104.dp
private val FieldHeight = 64.dp

/**
 * A whole number the person can raise and lower with the buttons or type directly. [value] is null while nothing is
 * chosen: then "+" starts at the lowest value, and anything typed is kept inside [range].
 */
@Composable
fun NumberStepper(
    value: Int?,
    range: IntRange,
    onValueChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    name: String? = null
) {
    val maxDigits = range.last.toString().length

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium, Alignment.CenterHorizontally)
    ) {
        StepperButton(
            icon = Icons.Default.Remove,
            description = stringResource(Res.string.stepper_decrease),
            enabled = value != null && value > range.first,
            onClick = { value?.let { onValueChange(it - 1) } }
        )

        Surface(
            modifier = Modifier.size(width = FieldWidth, height = FieldHeight),
            shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            BasicTextField(
                value = value?.toString().orEmpty(),
                onValueChange = { text ->
                    onValueChange(text.filter(Char::isDigit).take(maxDigits).toIntOrNull()?.takeIf { it > 0 }?.coerceIn(range))
                },
                singleLine = true,
                modifier = Modifier.fieldName(name),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.Center) {
                        if (value == null) {
                            Text(
                                text = stringResource(Res.string.value_unavailable),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }

        StepperButton(
            icon = Icons.Default.Add,
            description = stringResource(Res.string.stepper_increase),
            enabled = value == null || value < range.last,
            onClick = { onValueChange(value?.plus(1) ?: range.first) }
        )
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(ButtonSize),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Icon(imageVector = icon, contentDescription = description)
    }
}

private const val PLACEHOLDER_ALPHA = 0.5f
