package com.jrb.divishare.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

private val DefaultIllustrationSize = 140.dp

// The colors of the illustrations that change with the theme: the white of the objects, their shade and the blob,
// which takes the color of the app so the illustrations match the screens they are on. The ink stays as drawn.
private val PaperColor = Color(0xFFFFFFFF)
private val ShadeColor = Color(0xFFE7EAEE)
private val BlobColors = setOf(Color(0xFF64FCD9), Color(0xFF52C7A4))

private const val PAPER_MIX = 0.08f
private const val SHADE_MIX = 0.22f

// Dark themes show the illustrations with a light outline, like a sticker; the thickness is a fraction of the size
private const val HALO_FRACTION = 0.01f
// A light theme paints the blob with its accent only when it is light enough for the ink outlines to read on it
private const val LIGHT_BLOB_MIN_LUMINANCE = 0.25f
private val HaloDirections = listOf(
    1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f, 1f to 1f, -1f to -1f, 1f to -1f, -1f to 1f
)

private data class IllustrationPalette(val paper: Color, val shade: Color, val blob: Color, val halo: Color?)

// Light themes keep the whites as drawn; dark ones get a softer white and a light outline around the illustration
@Composable
private fun illustrationPalette(): IllustrationPalette {
    val scheme = MaterialTheme.colorScheme
    if (scheme.background.luminance() >= 0.5f) {
        val accentIsLight = scheme.primary.luminance() > LIGHT_BLOB_MIN_LUMINANCE
        return IllustrationPalette(
            paper = PaperColor,
            shade = ShadeColor,
            blob = if (accentIsLight) scheme.primary else scheme.primaryContainer,
            halo = null
        )
    }
    val paper = lerp(scheme.onBackground, scheme.background, PAPER_MIX)
    return IllustrationPalette(
        paper = paper,
        shade = lerp(scheme.onBackground, scheme.background, SHADE_MIX),
        blob = scheme.primaryContainer,
        halo = paper
    )
}

/** The illustration as a painter that follows the theme, so it reads well on light and dark backgrounds. */
@Composable
fun rememberIllustrationPainter(image: DrawableResource): Painter {
    val vector = vectorResource(image)
    val palette = illustrationPalette()
    val painter = rememberVectorPainter(remember(vector, palette) { vector.recolored(palette) })
    val halo = palette.halo ?: return painter
    return remember(painter, halo) { HaloPainter(painter, halo) }
}

// Draws the illustration once tinted in the halo color around it, and then as it is
private class HaloPainter(private val delegate: Painter, private val halo: Color) : Painter() {
    override val intrinsicSize: Size get() = delegate.intrinsicSize

    override fun DrawScope.onDraw() {
        val radius = size.minDimension * HALO_FRACTION
        val tint = ColorFilter.tint(halo)
        HaloDirections.forEach { (dx, dy) ->
            translate(left = dx * radius, top = dy * radius) { with(delegate) { draw(size, colorFilter = tint) } }
        }
        with(delegate) { draw(size) }
    }
}

/** A decorative illustration of a fixed size, for the top of dialogs, sheets and short forms. */
@Composable
fun IllustrationImage(
    image: DrawableResource,
    modifier: Modifier = Modifier,
    size: Dp = DefaultIllustrationSize
) {
    Image(
        painter = rememberIllustrationPainter(image),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

private fun Color.recolored(palette: IllustrationPalette): Color {
    val replacement = when (copy(alpha = 1f)) {
        PaperColor -> palette.paper
        ShadeColor -> palette.shade
        in BlobColors -> palette.blob
        else -> return this
    }
    return replacement.copy(alpha = alpha)
}

// Some illustrations draw the blob see-through and others solid; it is always solid so it matches the app's accent
private fun VectorPath.isBlob(): Boolean =
    (fill as? SolidColor)?.value?.copy(alpha = 1f) in BlobColors

private fun Brush?.recolored(palette: IllustrationPalette): Brush? =
    (this as? SolidColor)?.let { SolidColor(it.value.recolored(palette)) } ?: this

private fun ImageVector.recolored(palette: IllustrationPalette): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        tintColor = tintColor,
        tintBlendMode = tintBlendMode,
        autoMirror = autoMirror
    )
    root.forEach { builder.addRecolored(it, palette) }
    return builder.build()
}

private fun ImageVector.Builder.addRecolored(node: VectorNode, palette: IllustrationPalette) {
    when (node) {
        is VectorGroup -> {
            addGroup(
                name = node.name,
                rotate = node.rotation,
                pivotX = node.pivotX,
                pivotY = node.pivotY,
                scaleX = node.scaleX,
                scaleY = node.scaleY,
                translationX = node.translationX,
                translationY = node.translationY,
                clipPathData = node.clipPathData
            )
            node.forEach { addRecolored(it, palette) }
            clearGroup()
        }
        is VectorPath -> addPath(
            pathData = node.pathData,
            pathFillType = node.pathFillType,
            name = node.name,
            fill = node.fill.recolored(palette),
            fillAlpha = if (node.isBlob()) 1f else node.fillAlpha,
            stroke = node.stroke.recolored(palette),
            strokeAlpha = node.strokeAlpha,
            strokeLineWidth = node.strokeLineWidth,
            strokeLineCap = node.strokeLineCap,
            strokeLineJoin = node.strokeLineJoin,
            strokeLineMiter = node.strokeLineMiter,
            trimPathStart = node.trimPathStart,
            trimPathEnd = node.trimPathEnd,
            trimPathOffset = node.trimPathOffset
        )
    }
}
