package com.jrb.divishare.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import com.jrb.divishare.domain.model.ThemeMode
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DiviShareExtendedColors(
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val positiveBalance: Color,
    val negativeBalance: Color,
    val divider: Color
)

val LocalDiviShareColors = staticCompositionLocalOf<DiviShareExtendedColors> {
    error("DiviShareExtendedColors not provided. Wrap the content in DiviShareTheme.")
}

private val LightColorScheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = MintOnPrimary,
    primaryContainer = MintContainer,
    onPrimaryContainer = MintOnContainer,
    inversePrimary = MintPrimaryDark,
    secondary = SlateTealLight,
    onSecondary = Color.White,
    secondaryContainer = SlateTealContainerLight,
    onSecondaryContainer = SlateTealOnContainerLight,
    tertiary = OceanAccentLight,
    onTertiary = Color.White,
    tertiaryContainer = OceanContainerLight,
    onTertiaryContainer = OceanOnContainerLight,
    background = Gray50,
    onBackground = Gray800,
    surface = Color.White,
    onSurface = Gray800,
    surfaceVariant = Gray100,
    onSurfaceVariant = Gray600,
    surfaceTint = MintPrimary,
    inverseSurface = Gray800,
    inverseOnSurface = Gray50,
    error = ErrorCore,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorOnContainer,
    outline = Gray400,
    outlineVariant = Gray200,
    surfaceDim = Gray200,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Gray50,
    surfaceContainer = Gray100,
    surfaceContainerHigh = Gray200,
    surfaceContainerHighest = Gray300
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = MintOnPrimaryDark,
    primaryContainer = MintContainerDark,
    onPrimaryContainer = MintOnContainerDark,
    inversePrimary = MintPrimary,
    secondary = SlateTealDark,
    onSecondary = SlateTealOnDark,
    secondaryContainer = SlateTealContainerDark,
    onSecondaryContainer = SlateTealOnContainerDark,
    tertiary = OceanAccentDark,
    onTertiary = OceanOnDark,
    tertiaryContainer = OceanContainerDark,
    onTertiaryContainer = OceanOnContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkBackground,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = MintPrimaryDark,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    error = ErrorCoreDark,
    onError = ErrorOnCoreDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorOnContainerDark,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceDim = DarkBackground,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest
)

private val LightExtendedColors = DiviShareExtendedColors(
    warning = WarningCore,
    warningContainer = WarningContainer,
    onWarningContainer = WarningOnContainer,
    info = InfoCore,
    infoContainer = InfoContainer,
    onInfoContainer = InfoOnContainer,
    success = SuccessCore,
    successContainer = SuccessContainer,
    onSuccessContainer = SuccessOnContainer,
    positiveBalance = MintPrimary,
    negativeBalance = ErrorCore,
    divider = Gray200
)

private val DarkExtendedColors = DiviShareExtendedColors(
    warning = WarningCoreDark,
    warningContainer = WarningContainerDark,
    onWarningContainer = WarningOnContainerDark,
    info = InfoCoreDark,
    infoContainer = InfoContainerDark,
    onInfoContainer = InfoOnContainerDark,
    success = SuccessCoreDark,
    successContainer = SuccessContainerDark,
    onSuccessContainer = SuccessOnContainerDark,
    positiveBalance = MintPrimaryDark,
    negativeBalance = ErrorCoreDark,
    divider = DarkOutlineVariant
)

/** The palettes the app can wear: two that follow the system and two chosen by the person. */
enum class ThemeVariant { LIGHT, DARK, DRACULA, PAPER }

/** The palette a setting resolves to, given whether the system is in dark mode. */
fun themeVariantOf(mode: ThemeMode, systemIsDark: Boolean): ThemeVariant = when (mode) {
    ThemeMode.SYSTEM -> if (systemIsDark) ThemeVariant.DARK else ThemeVariant.LIGHT
    ThemeMode.LIGHT -> ThemeVariant.LIGHT
    ThemeMode.DARK -> ThemeVariant.DARK
    ThemeMode.DRACULA -> ThemeVariant.DRACULA
    ThemeMode.PAPER -> ThemeVariant.PAPER
}

fun paletteOf(variant: ThemeVariant): ColorScheme = when (variant) {
    ThemeVariant.LIGHT -> LightColorScheme
    ThemeVariant.DARK -> DarkColorScheme
    ThemeVariant.DRACULA -> DraculaColorScheme
    ThemeVariant.PAPER -> PaperColorScheme
}

private fun extendedColorsOf(variant: ThemeVariant): DiviShareExtendedColors = when (variant) {
    ThemeVariant.LIGHT -> LightExtendedColors
    ThemeVariant.DARK -> DarkExtendedColors
    ThemeVariant.DRACULA -> DraculaExtendedColors
    ThemeVariant.PAPER -> PaperExtendedColors
}

@Composable
fun DiviShareTheme(
    variant: ThemeVariant = if (isSystemInDarkTheme()) ThemeVariant.DARK else ThemeVariant.LIGHT,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalDiviShareColors provides extendedColorsOf(variant)) {
        MaterialTheme(colorScheme = paletteOf(variant), content = content)
    }
}

/** The light or the dark palette, for the places that only tell the two apart (previews). */
@Composable
fun DiviShareTheme(darkTheme: Boolean, content: @Composable () -> Unit) =
    DiviShareTheme(variant = if (darkTheme) ThemeVariant.DARK else ThemeVariant.LIGHT, content = content)

private const val DARK_LUMINANCE_THRESHOLD = 0.5f

object DiviShareTheme {
    val colors: DiviShareExtendedColors
        @Composable
        get() = LocalDiviShareColors.current

    /** True when the theme in use is the dark one, whatever decided it. */
    val isDark: Boolean
        @Composable
        get() = MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE_THRESHOLD
}