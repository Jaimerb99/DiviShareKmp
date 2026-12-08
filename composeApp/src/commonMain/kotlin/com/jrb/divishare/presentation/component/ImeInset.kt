package com.jrb.divishare.presentation.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Height of the keyboard as the window of the app sees it; sheets and dialogs live in windows of their own. */
val LocalRootImeHeight = compositionLocalOf { 0.dp }

@Composable
fun ProvideRootImeHeight(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val height: Dp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    CompositionLocalProvider(LocalRootImeHeight provides height, content = content)
}

/**
 * Lifts the content of a sheet above the keyboard. A sheet is drawn in its own window, which does not always
 * receive the keyboard insets, so the height seen by the window of the app is used when its own is empty.
 */
@Composable
fun Modifier.sheetImePadding(): Modifier {
    val density = LocalDensity.current
    val own = WindowInsets.ime.getBottom(density)
    val root = LocalRootImeHeight.current
    return if (own > 0 || root == 0.dp) imePadding() else padding(bottom = root)
}
