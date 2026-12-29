package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.theme.DiviShareDimens

/** The shape of every button with a text. */
internal val ButtonShape = RoundedCornerShape(DiviShareDimens.CornerRadiusSmall)

@Composable
private fun DiviButton(
    text: String,
    onClick: () -> Unit,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme

    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = DiviShareDimens.ButtonHeight),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            disabledContainerColor = scheme.surfaceVariant,
            disabledContentColor = scheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(
            horizontal = DiviShareDimens.SpacingLarge,
            vertical = DiviShareDimens.SpacingSmall
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TextButton(
    modifier: Modifier = Modifier,
    text: String,
    onClick: () -> Unit
) {
    DiviButton(text = text, onClick = onClick, fontSize = 15.sp, modifier = modifier)
}

@Composable
fun TextButtonBox(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    fontSize: Int = 16,
    onClick: () -> Unit
) {
    DiviButton(text = text, onClick = onClick, fontSize = fontSize.sp, modifier = modifier, enabled = enabled)
}

@Preview(showBackground = true, name = "Buttons")
@Composable
private fun ButtonsPreview() {
    PreviewSurface {
        Text("TextButton", style = MaterialTheme.typography.labelMedium)
        TextButton(text = "Primary Button", onClick = {})

        Text("TextButtonBox (enabled)", style = MaterialTheme.typography.labelMedium)
        TextButtonBox(text = "Continue", onClick = {})

        Text("TextButtonBox (disabled)", style = MaterialTheme.typography.labelMedium)
        TextButtonBox(text = "Not ready yet", enabled = false, onClick = {})
    }
}