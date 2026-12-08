package com.jrb.divishare.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Brand (Mint)
val MintPrimary = Color(0xFF52C7A4)
val MintOnPrimary = Color(0xFFFFFFFF)
val MintContainer = Color(0xFFD4F5E6)
val MintOnContainer = Color(0xFF0F5135)

val MintPrimaryDark = Color(0xFF6BDDB2)
val MintOnPrimaryDark = Color(0xFF00382A)
val MintContainerDark = Color(0xFF00513C)
val MintOnContainerDark = Color(0xFF8CF8CD)

// Secondary (Slate Teal)
val SlateTealLight = Color(0xFF3B665A)
val SlateTealContainerLight = Color(0xFFD6EBE3)
val SlateTealOnContainerLight = Color(0xFF0D382C)

val SlateTealDark = Color(0xFFB3CCC0)
val SlateTealOnDark = Color(0xFF1E352C)
val SlateTealContainerDark = Color(0xFF354B42)
val SlateTealOnContainerDark = Color(0xFFCFE9DC)

// Tertiary (Ocean)
val OceanAccentLight = Color(0xFF2E6B8A)
val OceanContainerLight = Color(0xFFD6ECFA)
val OceanOnContainerLight = Color(0xFF0A3147)

val OceanAccentDark = Color(0xFF86CFF0)
val OceanOnDark = Color(0xFF00344A)
val OceanContainerDark = Color(0xFF004C69)
val OceanOnContainerDark = Color(0xFFC4E7FF)

// Semantic states (light)
val ErrorCore = Color(0xFFEF4444)
val ErrorContainer = Color(0xFFFEE2E2)
val ErrorOnContainer = Color(0xFF7F1D1D)

val WarningCore = Color(0xFFF59E0B)
val WarningContainer = Color(0xFFFEF3C7)
val WarningOnContainer = Color(0xFF78350F)

val InfoCore = Color(0xFF3B82F6)
val InfoContainer = Color(0xFFDBEAFE)
val InfoOnContainer = Color(0xFF1E3A8A)

val SuccessCore = Color(0xFF10B981)
val SuccessContainer = Color(0xFFD1FAE5)
val SuccessOnContainer = Color(0xFF064E3B)

// Semantic states (dark)
val ErrorCoreDark = Color(0xFFFFB4AB)
val ErrorOnCoreDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val ErrorOnContainerDark = Color(0xFFFFDAD6)

val WarningCoreDark = Color(0xFFF5C25B)
val WarningContainerDark = Color(0xFF5A4300)
val WarningOnContainerDark = Color(0xFFFFDEA0)

val InfoCoreDark = Color(0xFFA5C8FF)
val InfoContainerDark = Color(0xFF1E4A7A)
val InfoOnContainerDark = Color(0xFFD4E3FF)

val SuccessCoreDark = Color(0xFF8BD9A0)
val SuccessContainerDark = Color(0xFF1B5130)
val SuccessOnContainerDark = Color(0xFFA7F5BC)

// Light neutrals
val Gray50 = Color(0xFFF8FAFC)
val Gray100 = Color(0xFFF1F5F9)
val Gray200 = Color(0xFFE2E8F0)
val Gray300 = Color(0xFFCBD5E1)
val Gray400 = Color(0xFF94A3B8)
val Gray500 = Color(0xFF64748B)
val Gray600 = Color(0xFF475569)
val Gray800 = Color(0xFF1E293B)
val Gray900 = Color(0xFF0F172A)

// Dark neutrals (green-tinted tonal ramp)
val DarkSurfaceLowest = Color(0xFF0A0E0D)
val DarkBackground = Color(0xFF0F1412)
val DarkSurfaceLow = Color(0xFF171C1A)
val DarkSurfaceContainer = Color(0xFF1B201E)
val DarkSurfaceHigh = Color(0xFF252B28)
val DarkSurfaceHighest = Color(0xFF303633)
val DarkSurfaceBright = Color(0xFF353A38)
val DarkOnSurface = Color(0xFFDFE4E1)
val DarkOnSurfaceVariant = Color(0xFFBFC9C3)
val DarkOutline = Color(0xFF89938D)
val DarkOutlineVariant = Color(0xFF404944)
val DarkInverseSurface = Color(0xFFDFE4E1)
val DarkInverseOnSurface = Color(0xFF2C3230)

@Preview(name = "Light Theme", showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun LightPalettePreview() {
    ThemePreviewContent(darkTheme = false)
}

@Preview(name = "Dark Theme", showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun DarkPalettePreview() {
    ThemePreviewContent(darkTheme = true)
}

@Composable
private fun ThemePreviewContent(darkTheme: Boolean) {
    DiviShareTheme(darkTheme = darkTheme) {
        val scheme = MaterialTheme.colorScheme
        val extended = DiviShareTheme.colors

        Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(DiviShareDimens.SpacingMedium),
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge)
            ) {
                Text(
                    text = if (darkTheme) "DiviShare — Dark Theme" else "DiviShare — Light Theme",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    shape = RoundedCornerShape(DiviShareDimens.CornerRadius)
                ) {
                    Column(
                        modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
                        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
                    ) {
                        Text(
                            text = "Viaje a Asturias",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Te deben: +124,50 €",
                                color = extended.positiveBalance,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Debes: -32,00 €",
                                color = extended.negativeBalance,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = extended.divider)
                        OutlinedCard(
                            colors = CardDefaults.outlinedCardColors(containerColor = scheme.surfaceContainerHigh),
                            border = BorderStroke(1.dp, scheme.outlineVariant)
                        ) {
                            Text(
                                text = "Superficie elevada (input / item secundario)",
                                modifier = Modifier.padding(DiviShareDimens.SpacingMedium),
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
                            SemanticBadge("Pagado", extended.successContainer, extended.onSuccessContainer)
                            SemanticBadge("Pendiente", extended.warningContainer, extended.onWarningContainer)
                            SemanticBadge("Info", extended.infoContainer, extended.onInfoContainer)
                        }
                        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Text("Acción principal")
                        }
                    }
                }

                ColorGroup(
                    title = "Brand & Surfaces",
                    colors = listOf(
                        "primary" to scheme.primary,
                        "primaryContainer" to scheme.primaryContainer,
                        "background" to scheme.background,
                        "surfaceContainerLow" to scheme.surfaceContainerLow,
                        "surfaceContainer" to scheme.surfaceContainer,
                        "surfaceContainerHigh" to scheme.surfaceContainerHigh,
                        "surfaceContainerHighest" to scheme.surfaceContainerHighest,
                        "outlineVariant" to scheme.outlineVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun SemanticBadge(label: String, container: Color, content: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall))
            .background(container)
            .padding(horizontal = DiviShareDimens.SpacingSmall + 2.dp, vertical = DiviShareDimens.SpacingExtraSmall)
    ) {
        Text(
            text = label,
            color = content,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ColorGroup(title: String, colors: List<Pair<String, Color>>) {
    val swatchShape = RoundedCornerShape(DiviShareDimens.SpacingSmall)

    Column(verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        colors.chunked(2).forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
            ) {
                rowColors.forEach { (name, color) ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .weight(0.45f)
                                .clip(swatchShape)
                                .background(color)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, swatchShape)
                        )
                        Text(
                            text = name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}