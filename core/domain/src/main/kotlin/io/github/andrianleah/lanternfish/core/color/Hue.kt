package io.github.andrianleah.lanternfish.core.color

import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * A colour without its lightness, as OKLab's [a] and [b]: an app's, or a photo's. Everything drawn for it is a [tone] of
 * it, from black at 0 to white at 1, and tones of the same lightness look equally bright whatever the hue.
 */
data class Hue(val a: Float, val b: Float) {
    /** How colourful it is: 0 is grey. */
    val strength: Float get() = hypot(a, b)

    /** The tone of this [lightness], [strong] times as colourful as the hue itself. */
    fun tone(lightness: Float, strong: Float = 1f): Argb {
        val x = a * strong
        val y = b * strong
        val l = cube(lightness + 0.3963378f * x + 0.2158038f * y)
        val m = cube(lightness - 0.1055613f * x - 0.0638542f * y)
        val s = cube(lightness - 0.0894842f * x - 1.2914855f * y)
        return Argb.rgb(
            encode(4.0767417f * l - 3.3077116f * m + 0.2309699f * s),
            encode(-1.2684380f * l + 2.6097574f * m - 0.3413194f * s),
            encode(-0.0041961f * l - 0.7034186f * m + 1.7076147f * s),
        )
    }

    private fun atMost(limit: Float) = if (strength <= limit) this else Hue(a * limit / strength, b * limit / strength)

    companion object {
        val Grey = Hue(0f, 0f)

        /** What the strongest brands are brought down to: more would glow on the TV. */
        private const val MOST = 0.17f
        private const val PHOTO_LEAST = 0.03f
        private const val PHOTO_MOST = 0.15f

        fun of(color: Argb): Hue = oklab(color).atMost(MOST)

        /**
         * A photo's hue, from a few hundred of its [pixels] (0xAARRGGBB): its more colourful ones count more, or a red
         * sail on a grey sea would give grey. Never quite grey, nor too strong for a screenful.
         */
        fun ofPhoto(pixels: IntArray): Hue {
            var a = 0f
            var b = 0f
            var total = 0f
            for (pixel in pixels) {
                val hue = oklab(Argb(pixel))
                val weight = hue.strength.pow(1.5f)
                a += hue.a * weight
                b += hue.b * weight
                total += weight
            }
            if (total < 1e-6f) return Grey
            val mean = Hue(a / total, b / total)
            if (mean.strength < 1e-4f) return Grey
            val strength = (mean.strength * 1.1f).coerceIn(PHOTO_LEAST, PHOTO_MOST)
            return Hue(mean.a * strength / mean.strength, mean.b * strength / mean.strength)
        }

        private fun oklab(color: Argb): Hue {
            val r = decode(color.red)
            val g = decode(color.green)
            val b = decode(color.blue)
            val l = cbrt(0.4122215f * r + 0.5363325f * g + 0.0514460f * b)
            val m = cbrt(0.2119035f * r + 0.6806995f * g + 0.1073970f * b)
            val s = cbrt(0.0883025f * r + 0.2817188f * g + 0.6299787f * b)
            return Hue(
                1.9779985f * l - 2.4285922f * m + 0.4505937f * s,
                0.0259040f * l + 0.7827718f * m - 0.8086758f * s,
            )
        }

        private fun cube(x: Float) = x * x * x

        private fun decode(channel: Int): Float {
            val c = channel / 255f
            return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        }

        private fun encode(linear: Float): Int {
            val c = if (linear <= 0.0031308f) linear * 12.92f else 1.055f * linear.pow(1f / 2.4f) - 0.055f
            return (c * 255f).roundToInt()
        }
    }
}
