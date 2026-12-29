package com.jrb.divishare.presentation

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.jrb.divishare.domain.model.ThemeMode
import com.jrb.divishare.presentation.theme.paletteOf
import com.jrb.divishare.presentation.theme.themeVariantOf
import kotlin.test.Test
import kotlin.test.assertTrue

/** What is written can be read in every theme. The mint of the light one, on purpose, is not looked at: it is the brand. */
class ThemeContrastTest {
    private val themes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.DRACULA, ThemeMode.PAPER)

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(least: Float, themes: List<ThemeMode> = this.themes, pairs: ColorScheme.() -> Map<String, Pair<Color, Color>>) = themes.forEach { mode ->
        paletteOf(themeVariantOf(mode, systemIsDark = false)).pairs().forEach { (name, colors) ->
            val found = contrast(colors.first, colors.second)
            assertTrue(found >= least, "$mode, $name: $found")
        }
    }

    @Test
    fun texts() = check(least = 4.5f) {
        mapOf(
            "text" to (onBackground to background), "text on a sheet" to (onSurface to surface), "text on a card" to (onSurface to surfaceVariant),
            "quiet text" to (onSurfaceVariant to background), "quiet text on a card" to (onSurfaceVariant to surfaceVariant),
            "container" to (onPrimaryContainer to primaryContainer), "tonal button" to (onSecondaryContainer to secondaryContainer),
            "destructive button" to (onErrorContainer to errorContainer), "error" to (error to background), "error button" to (onError to error)
        )
    }

    @Test
    fun titlesAndButtons() = check(least = 4.5f, themes = themes - ThemeMode.LIGHT) {
        mapOf("title" to (primary to background), "title on a card" to (primary to surfaceVariant), "button" to (onPrimary to primary))
    }
}
