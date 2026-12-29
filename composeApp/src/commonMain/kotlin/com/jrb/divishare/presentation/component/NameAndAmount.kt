package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens

/** From this size of the letters on, two things side by side do not fit in a phone. */
const val LARGE_LETTERS = 1.3f

private val DigitWidth = 9.dp
private val NameRoom = 96.dp

/** A name and what falls to it, side by side. With large letters or a very long amount it goes under: the name would have no room. */
@Composable
fun NameAndAmount(amount: String, modifier: Modifier = Modifier, name: @Composable () -> Unit, value: @Composable () -> Unit) {
    BoxWithConstraints(modifier) {
        val needed = (NameRoom + DigitWidth * amount.length) * LocalDensity.current.fontScale
        if (maxWidth >= needed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
            ) {
                Column(modifier = Modifier.weight(1f)) { name() }
                Column(horizontalAlignment = Alignment.End) { value() }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                name()
                value()
            }
        }
    }
}

/** Two buttons of the same width, or one under the other with large letters: the words would be broken in two. */
@Composable
fun TwoButtons(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (LocalDensity.current.fontScale > LARGE_LETTERS) {
        Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            second(Modifier.fillMaxWidth())
            first(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}
