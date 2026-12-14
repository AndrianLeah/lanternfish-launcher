package io.github.andrianleah.lanternfish.core.color

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@JvmInline
value class Argb(val value: Int) {
    val red: Int get() = (value shr 16) and 0xFF
    val green: Int get() = (value shr 8) and 0xFF
    val blue: Int get() = value and 0xFF

    fun hex(): String = String.format(Locale.ROOT, "#%02X%02X%02X", red, green, blue)

    /** amount × this + (1 − amount) × base, per channel. */
    fun mixInto(base: Argb, amount: Float): Argb = rgb(
        mix(red, base.red, amount),
        mix(green, base.green, amount),
        mix(blue, base.blue, amount),
    )

    /** this + f × (255 − this), per channel. */
    fun lighten(f: Float): Argb = rgb(
        (red + f * (255 - red)).roundToInt(),
        (green + f * (255 - green)).roundToInt(),
        (blue + f * (255 - blue)).roundToInt(),
    )

    /** this × (1 − f), per channel. */
    fun darken(f: Float): Argb = rgb(
        (red * (1 - f)).roundToInt(),
        (green * (1 - f)).roundToInt(),
        (blue * (1 - f)).roundToInt(),
    )

    /** Returns [hue in degrees 0–360, saturation 0–1, lightness 0–1]. */
    fun toHsl(): FloatArray {
        val r = red / 255f
        val g = green / 255f
        val b = blue / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val d = maxC - minC
        val l = (maxC + minC) / 2f
        if (d == 0f) return floatArrayOf(0f, 0f, l)
        val s = d / (1f - abs(2f * l - 1f))
        val h = when (maxC) {
            r -> ((g - b) / d).mod(6f)
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } * 60f
        return floatArrayOf(h, s, l)
    }

    companion object {
        fun rgb(r: Int, g: Int, b: Int): Argb =
            Argb((0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255))

        fun parse(hex: String): Argb {
            val s = hex.removePrefix("#")
            require(s.length == 6) { "Expected #RRGGBB, got $hex" }
            return Argb((0xFF shl 24) or s.toInt(16))
        }

        fun fromHsl(h: Float, s: Float, l: Float): Argb {
            val hue = ((h % 360f) + 360f) % 360f
            val c = (1f - abs(2f * l - 1f)) * s
            val x = c * (1f - abs((hue / 60f) % 2f - 1f))
            val m = l - c / 2f
            val (r, g, b) = when {
                hue < 60f -> Triple(c, x, 0f)
                hue < 120f -> Triple(x, c, 0f)
                hue < 180f -> Triple(0f, c, x)
                hue < 240f -> Triple(0f, x, c)
                hue < 300f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
            return rgb(((r + m) * 255f).roundToInt(), ((g + m) * 255f).roundToInt(), ((b + m) * 255f).roundToInt())
        }

        private fun mix(a: Int, base: Int, amount: Float): Int = (amount * a + (1 - amount) * base).roundToInt()
    }
}
