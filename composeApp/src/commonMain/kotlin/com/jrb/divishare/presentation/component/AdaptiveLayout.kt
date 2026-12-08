package com.jrb.divishare.presentation.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens

enum class WindowWidthClass { Compact, Medium, Expanded }

private val MediumBreakpoint = 600.dp
private val ExpandedBreakpoint = 840.dp

fun windowWidthClassOf(width: Dp): WindowWidthClass = when {
    width >= ExpandedBreakpoint -> WindowWidthClass.Expanded
    width >= MediumBreakpoint -> WindowWidthClass.Medium
    else -> WindowWidthClass.Compact
}

// Classifies the width actually available, so it reacts to folding, rotation and split-screen
@Composable
fun AdaptiveLayout(
    modifier: Modifier = Modifier,
    content: @Composable (WindowWidthClass) -> Unit
) {
    BoxWithConstraints(modifier) { content(windowWidthClassOf(maxWidth)) }
}

/**
 * Form-style screen: [hero] and [content] side by side on expanded widths,
 * stacked in a centered, scrollable column otherwise.
 * Owns window insets, so [topBar] must not apply its own.
 */
@Composable
fun AdaptiveScreen(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    hero: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().clearFocusOnTap()) {
            topBar()
            AdaptiveLayout(Modifier.weight(1f).fillMaxWidth()) { widthClass ->
                if (hero != null && widthClass == WindowWidthClass.Expanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = DiviShareDimens.SpacingExtraLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraLarge)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = hero
                        )
                        FormColumn(modifier = Modifier.weight(1f), content = content)
                    }
                } else {
                    FormColumn(modifier = Modifier.fillMaxSize(), hero = hero, content = content)
                }
            }
        }
    }
}

@Composable
private fun FormColumn(
    modifier: Modifier = Modifier,
    hero: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier) {
        // heightIn(min) goes after verticalScroll so short content stays vertically centered
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = DiviShareDimens.ScreenPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hero != null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = DiviShareDimens.FormMaxWidth)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = hero
                )
                Spacer(modifier = Modifier.height(DiviShareDimens.SpacingLarge))
            }
            Column(
                modifier = Modifier
                    .widthIn(max = DiviShareDimens.FormMaxWidth)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

@Composable
internal fun Modifier.clearFocusOnTap(): Modifier {
    val focusManager = LocalFocusManager.current
    return pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } }
}