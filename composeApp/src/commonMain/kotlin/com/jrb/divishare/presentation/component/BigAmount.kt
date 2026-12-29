package com.jrb.divishare.presentation.component

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val SmallestAmount = 14.sp

/** The figure that matters in a screen, in one line: with large letters it is made to fit, as a number cut in two is read wrong. */
@Composable
fun BigAmount(text: String, style: TextStyle, color: Color) = Text(
    text = text,
    style = style,
    fontWeight = FontWeight.Bold,
    color = color,
    maxLines = 1,
    autoSize = TextAutoSize.StepBased(minFontSize = SmallestAmount, maxFontSize = style.fontSize)
)
