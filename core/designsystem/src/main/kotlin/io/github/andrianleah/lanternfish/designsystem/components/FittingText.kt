package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * A name as large as [style] says, or smaller if it has to be, down to [smallest], to fit [width] and [height] in two
 * lines: no word is ever broken in the middle, unless it is too long even then. The [color] is read as it is drawn.
 */
@Composable
fun FittingText(
    text: String,
    style: TextStyle,
    width: Dp,
    smallest: TextUnit,
    color: ColorProducer,
    modifier: Modifier = Modifier,
    height: Dp = Dp.Infinity,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fitted = remember(text, style, width, height, density) {
        val most = with(density) { (if (height == Dp.Infinity) Float.MAX_VALUE else height.toPx()) / 1.sp.toPx() }
        val words = NameWidths.of(text, style, density.density, measurer)
        style.copy(fontSize = words.fit(style, with(density) { width.toPx() }, most, smallest.value).sp)
    }
    BasicText(text, modifier.width(width), style = fitted, maxLines = 2, overflow = TextOverflow.Ellipsis, color = color)
}

/**
 * How wide the words of a name are at the size of their style. Every other size is in proportion, so a name is measured
 * once, and the right size is a matter of arithmetic: measuring it at one size after the other took several frames, just
 * as the focus moved.
 */
internal class NameWidths(private val words: FloatArray, private val space: Float) {
    /** The size, in sp, at which the words fit [width] pixels and [height] sp, in two lines at most. */
    fun fit(style: TextStyle, width: Float, height: Float, smallest: Float): Float {
        val full = style.fontSize.value
        val line = if (style.lineHeight.isEm) style.lineHeight.value else 1.2f
        var size = full
        while (size > smallest) {
            val lines = lines(width * full / size)
            if (lines in 1..2 && lines * line * size <= height) return size
            size -= STEP
        }
        return smallest
    }

    /** How many lines the words take in [width] at full size; 0 when one is wider than that on its own. */
    private fun lines(width: Float): Int {
        var lines = 1
        var filled = 0f
        for (word in words) {
            if (word * SAFETY > width) return 0
            val next = if (filled == 0f) word else filled + space + word
            if (next * SAFETY <= width) {
                filled = next
            } else {
                lines++
                filled = word
            }
        }
        return lines
    }

    companion object {
        private const val STEP = 2f

        /** A hair of room, for what rounding does to a line. */
        private const val SAFETY = 1.015f

        /** The names measured last: the same few come back with every move of the focus. */
        private val known = object : LinkedHashMap<Triple<String, TextStyle, Float>, NameWidths>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: Map.Entry<Triple<String, TextStyle, Float>, NameWidths>) = size > 64
        }

        fun of(text: String, style: TextStyle, density: Float, measurer: TextMeasurer): NameWidths =
            known.getOrPut(Triple(text, style, density)) {
                fun measure(s: String) = measurer.measure(s, style, softWrap = false, maxLines = 1).size.width.toFloat()
                val words = text.split(' ', '\n').filter { it.isNotEmpty() }
                NameWidths(FloatArray(words.size) { measure(words[it]) }, (measure("n n") - measure("nn")).coerceAtLeast(0f))
            }
    }
}
