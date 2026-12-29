package com.jrb.divishare.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.QrCode

private const val WINDOW_SHARE = 0.35f

// Always black on white, also in the dark themes: the other way round many cameras do not read it
@Composable
fun QrImage(text: String, description: String, size: Dp = 180.dp) {
    // On a phone on its side it leaves room for what goes under it
    val shown = minOf(size, windowSize().height * WINDOW_SHARE)
    val code = remember(text) { QrCode.of(text) } ?: return
    Canvas(
        modifier = Modifier
            .background(Color.White, RoundedCornerShape(DiviShareDimens.CornerRadiusSmall))
            .padding(DiviShareDimens.SpacingMedium)
            .size(shown)
            .semantics { contentDescription = description }
    ) {
        // Whole pixels, or thin white lines would show between the squares
        val side = (this.size.width / code.size).toInt().coerceAtLeast(1).toFloat()
        val start = (this.size.width - side * code.size) / 2
        for (y in 0 until code.size) for (x in 0 until code.size) {
            if (code[x, y]) drawRect(Color.Black, Offset(start + x * side, start + y * side), Size(side, side))
        }
    }
}
