package com.jrb.divishare.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Dracula: purple accent over a blue-gray night background
private val DraculaBackground = Color(0xFF282A36)
private val DraculaCurrentLine = Color(0xFF44475A)
private val DraculaForeground = Color(0xFFF8F8F2)
private val DraculaMutedText = Color(0xFFC5C8E0)
private val DraculaComment = Color(0xFF6272A4)
private val DraculaPurple = Color(0xFFBD93F9)
private val DraculaPink = Color(0xFFFF79C6)
private val DraculaCyan = Color(0xFF8BE9FD)
private val DraculaGreen = Color(0xFF50FA7B)
private val DraculaRed = Color(0xFFFF5555)
private val DraculaOrange = Color(0xFFFFB86C)

internal val DraculaColorScheme = darkColorScheme(
    primary = DraculaPurple,
    onPrimary = DraculaBackground,
    primaryContainer = Color(0xFF4B3F72),
    onPrimaryContainer = Color(0xFFE9DCFF),
    inversePrimary = Color(0xFF6B4FB3),
    secondary = DraculaPink,
    onSecondary = DraculaBackground,
    secondaryContainer = Color(0xFF5A3050),
    onSecondaryContainer = Color(0xFFFFD9EE),
    tertiary = DraculaCyan,
    onTertiary = DraculaBackground,
    tertiaryContainer = Color(0xFF2F5560),
    onTertiaryContainer = Color(0xFFD5F6FF),
    background = DraculaBackground,
    onBackground = DraculaForeground,
    surface = DraculaBackground,
    onSurface = DraculaForeground,
    surfaceVariant = Color(0xFF343746),
    onSurfaceVariant = DraculaMutedText,
    surfaceTint = DraculaPurple,
    inverseSurface = DraculaForeground,
    inverseOnSurface = DraculaBackground,
    error = DraculaRed,
    onError = DraculaBackground,
    errorContainer = Color(0xFF6B2A2E),
    onErrorContainer = Color(0xFFFFD9D9),
    outline = DraculaComment,
    outlineVariant = DraculaCurrentLine,
    surfaceDim = Color(0xFF21222C),
    surfaceBright = Color(0xFF3C3F52),
    surfaceContainerLowest = Color(0xFF21222C),
    surfaceContainerLow = Color(0xFF2E303E),
    surfaceContainer = Color(0xFF343746),
    surfaceContainerHigh = Color(0xFF3C3F52),
    surfaceContainerHighest = DraculaCurrentLine
)

internal val DraculaExtendedColors = DiviShareExtendedColors(
    warning = DraculaOrange,
    warningContainer = Color(0xFF5A4020),
    onWarningContainer = Color(0xFFFFE2C0),
    info = DraculaCyan,
    infoContainer = Color(0xFF2F5560),
    onInfoContainer = Color(0xFFD5F6FF),
    success = DraculaGreen,
    successContainer = Color(0xFF1E5A33),
    onSuccessContainer = Color(0xFFC8FFD8),
    positiveBalance = DraculaGreen,
    negativeBalance = DraculaRed,
    divider = DraculaCurrentLine
)

// Paper: a quiet light theme, warm off-white with a graphite accent and no saturated colors
private val PaperBackground = Color(0xFFF5F4F0)
private val PaperInk = Color(0xFF22262B)
private val PaperGraphite = Color(0xFF3F4A5A)
private val PaperLine = Color(0xFFDEDBD3)
private val PaperError = Color(0xFFB3261E)

internal val PaperColorScheme = lightColorScheme(
    primary = PaperGraphite,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E6EA),
    onPrimaryContainer = Color(0xFF1F2733),
    inversePrimary = Color(0xFFB8C4D6),
    secondary = Color(0xFF6B7280),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E5E0),
    onSecondaryContainer = Color(0xFF2A2D33),
    tertiary = Color(0xFF7A6A4F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE4D3),
    onTertiaryContainer = Color(0xFF3A2F1C),
    background = PaperBackground,
    onBackground = PaperInk,
    surface = Color(0xFFFBFAF7),
    onSurface = PaperInk,
    surfaceVariant = Color(0xFFECEAE4),
    onSurfaceVariant = Color(0xFF5B5F66),
    surfaceTint = PaperGraphite,
    inverseSurface = Color(0xFF2B2F35),
    inverseOnSurface = PaperBackground,
    error = PaperError,
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF9A9CA0),
    outlineVariant = PaperLine,
    surfaceDim = Color(0xFFD9D6CF),
    surfaceBright = Color(0xFFFBFAF7),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F6F2),
    surfaceContainer = Color(0xFFF1EFEA),
    surfaceContainerHigh = Color(0xFFE9E6E0),
    surfaceContainerHighest = Color(0xFFE0DDD6)
)

internal val PaperExtendedColors = DiviShareExtendedColors(
    warning = Color(0xFFB7791F),
    warningContainer = Color(0xFFF6E7C8),
    onWarningContainer = Color(0xFF5A3C08),
    info = Color(0xFF3B6A9B),
    infoContainer = Color(0xFFDCE8F4),
    onInfoContainer = Color(0xFF163453),
    success = Color(0xFF3F7D58),
    successContainer = Color(0xFFDCEBE1),
    onSuccessContainer = Color(0xFF163C26),
    positiveBalance = Color(0xFF3F7D58),
    negativeBalance = PaperError,
    divider = PaperLine
)
