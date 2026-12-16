package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.isSpecified
import io.github.andrianleah.lanternfish.designsystem.LocalDisplayScale
import kotlin.math.roundToInt

/**
 * An app's icon to draw at any size, and at another the next frame: a glyph as the outline it is, so that it stays sharp
 * while it grows, a picture in a circle, a letter in a disc.
 */
@Stable
internal sealed interface IconArt {
    /** Draws it [size] large around [centre], in [ink]; [back] is what is behind it, for the letter cut in the disc. */
    fun DrawScope.drawIcon(centre: Offset, size: Float, ink: Color, back: Color)
}

/**
 * [source] as art to draw. A picture drawn as [large] as this on a display larger than the window, larger than its
 * small copy, is drawn from a copy made at that size once it is ready; until then, and if it cannot be made, from the
 * small one.
 */
@Composable
internal fun rememberIconArt(source: IconSource, large: Dp = Dp.Unspecified): IconArt {
    val measurer = rememberTextMeasurer()
    val letter = MaterialTheme.typography.bodySmall
    val copy = rememberLargeCopy(source, large)
    return remember(source, letter, copy) {
        when (source) {
            is IconSource.Glyph -> GlyphArt(source.vector)
            is IconSource.Picture -> PictureArt(copy ?: source.bitmap)
            is IconSource.Letter -> LetterArt(
                measurer.measure(source.letter, letter.copy(fontWeight = FontWeight.Bold, fontSize = AppIconTokens.LetterMeasure)),
            )
        }
    }
}

/** A large copy and the picture it was made for. */
private class LargeCopy(val source: IconSource, val bitmap: ImageBitmap)

/**
 * The copy of [source] made at [large] in the display's pixels, when it is a picture whose small copy is smaller; null
 * otherwise, and until it is ready. It is let go when the picture no longer needs it.
 */
@Composable
private fun rememberLargeCopy(source: IconSource, large: Dp): ImageBitmap? {
    val maker = (source as? IconSource.Picture)?.large
    val scale = LocalDisplayScale.current
    val px = if (large.isSpecified) (with(LocalDensity.current) { large.toPx() } * scale).roundToInt() else 0
    val wanted = maker != null && px > (source as IconSource.Picture).bitmap.width
    val copy by produceState<LargeCopy?>(null, source, px) {
        value = null
        if (wanted) value = maker?.at(px)?.let { LargeCopy(source, it) }
    }
    // For the frame before a new picture's copy starts loading, the last one is another app's.
    return copy?.takeIf { it.source == source }?.bitmap
}

private class GlyphArt(private val vector: ImageVector) : IconArt {
    private val paths = ArrayList<Path>().also { collect(vector.root, Matrix(), it) }

    override fun DrawScope.drawIcon(centre: Offset, size: Float, ink: Color, back: Color) {
        if (size <= 0f) return
        withTransform({
            translate(centre.x - size / 2, centre.y - size / 2)
            scale(size / vector.viewportWidth, size / vector.viewportHeight, Offset.Zero)
        }) {
            for (path in paths) drawPath(path, ink)
        }
    }

    private fun collect(group: VectorGroup, outer: Matrix, into: MutableList<Path>) {
        val matrix = Matrix().apply {
            translate(group.translationX + group.pivotX, group.translationY + group.pivotY)
            rotateZ(group.rotation)
            scale(group.scaleX, group.scaleY)
            translate(-group.pivotX, -group.pivotY)
            this *= outer
        }
        for (node in group) {
            when (node) {
                is VectorGroup -> collect(node, matrix, into)
                // A path with no fill is an outline drawn for something else: a glyph is made of filled ones.
                is VectorPath -> if (node.fill != null) {
                    into += node.pathData.toPath().apply {
                        fillType = node.pathFillType
                        transform(matrix)
                    }
                }
            }
        }
    }
}

internal class PictureArt(val bitmap: ImageBitmap) : IconArt {
    private val circle = Path()

    override fun DrawScope.drawIcon(centre: Offset, size: Float, ink: Color, back: Color) {
        if (size < 1f) return
        val box = Rect(centre, size / 2)
        circle.rewind()
        circle.addOval(box)
        clipPath(circle) {
            drawImage(
                bitmap,
                dstOffset = IntOffset(box.left.roundToInt(), box.top.roundToInt()),
                dstSize = IntSize(size.roundToInt(), size.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

private class LetterArt(private val letter: TextLayoutResult) : IconArt {
    override fun DrawScope.drawIcon(centre: Offset, size: Float, ink: Color, back: Color) {
        if (size <= 0f) return
        drawCircle(ink, size / 2, centre)
        val scale = size * AppIconTokens.LETTER_SHARE / (AppIconTokens.LetterMeasure.value * density)
        withTransform({ scale(scale, scale, centre) }) {
            drawText(letter, back, centre - Offset(letter.size.width / 2f, letter.size.height / 2f))
        }
    }
}
