package com.jrb.divishare.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.jrb.divishare.platform.fieldNameHidesItsText

/** What the field inside is for, written over it: the reader of the screen says it with the field. */
internal val LocalFieldName = compositionLocalOf<String?> { null }

/** Without a name, the reader of the screen only says that there is a box to write in. */
internal fun Modifier.fieldName(name: String?): Modifier = if (name.isNullOrBlank()) this else semantics {
    // On Android the description of a field is read instead of what is written in it, and the state as well as it
    if (fieldNameHidesItsText) stateDescription = name else contentDescription = name
}

private const val MOST_GROWTH = 1.5f

/** Something that holds text in a fixed width, for whoever has the letters larger. Up to a point, or it would not fit in the screen. */
internal val Dp.withLetters: Dp
    @Composable @ReadOnlyComposable
    get() = this * LocalDensity.current.fontScale.coerceIn(1f, MOST_GROWTH)

/** Letters that are part of a drawing of a fixed size: they do not grow, or they would come out of it. */
@Composable
@ReadOnlyComposable
internal fun Dp.asLetters(): TextUnit = with(LocalDensity.current) { toSp() }
