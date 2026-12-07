package com.jrb.divishare.presentation.component

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Height the floating bottom bar takes over the content. The content is drawn up to the edge of the
 * (rounded) bar instead of ending above it, so scrollable screens add this to their bottom padding
 * to let the last item scroll clear of the bar.
 */
val LocalBottomBarInset = compositionLocalOf { 0.dp }
