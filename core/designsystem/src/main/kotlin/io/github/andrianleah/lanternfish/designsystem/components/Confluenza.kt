package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.withTranslation
import io.github.andrianleah.lanternfish.designsystem.components.StartScreenTokens as T
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Draws Confluenza, the start: two beams, amber and coral, cross the screen and fold into Marea, which swims until the
 * home is ready and then opens it through a Cookie12 shape that grows from its belly. It is `design/marea/confluenza.js`
 * drawn natively: [draw] takes the picture's motion time and how far the home is open (see [StartTimeline]).
 *
 * Everything it can make once is made here: the curves sampled, the shape's outline, the paths, paints and gradients.
 * A frame only fills the paths again and draws: it allocates nothing, and the only clip is the coral beam's, for the
 * belly's light (and, while the home opens, the hole). Gradients are drawn in their own unit space, placed by moving
 * the canvas, so no shader changes from frame to frame; the formation's changing gradient is one of [STEPS] made here.
 * The home is under this picture: the hole is left undrawn, so it needs no layer.
 */
internal class ConfluenzaRenderer(
    /** The black of everything around the picture, and of the eye: the theme's background. */
    private val background: Int,
) {
    private val large = T.Large.map(::sampled)
    private val cross = T.Cross.map(::sampled)

    // The Cookie12 outline: its distance from the centre in each of ShapeTable's directions, and those directions.
    private val outline = cookieOutline()
    private val outlineCos = FloatArray(outline.size) { cos(it * TURN / outline.size) }
    private val outlineSin = FloatArray(outline.size) { sin(it * TURN / outline.size) }
    private val innermost = outline.min()

    // One beam's outline, both edges, in screen units; as many points as two sampled edges hold.
    private val xs = FloatArray(2 * (SAMPLES + 2))
    private val ys = FloatArray(2 * (SAMPLES + 2))

    private val amber = Path()
    private val coral = Path()
    private val unit = Path()
    private val hole = Path()
    private val surround = Path()
    private val rim = Path()

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val amberPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val coralPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            T.LIGHT_FROM_X, T.LIGHT_FROM_Y, T.LIGHT_TO_X, T.LIGHT_TO_Y,
            T.Light[0].toArgb(), T.Light[1].toArgb(), Shader.TileMode.CLAMP,
        )
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = glow(1f) }
    private val bellyGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = glow(T.GLOW_BELLY) }
    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 1f, T.Rim.map { it.toArgb() }.toIntArray(), null, Shader.TileMode.CLAMP)
    }
    private val amberShaders = Array(STEPS + 1) { beam(T.Amber, it / STEPS.toFloat()) }
    private val coralShaders = Array(STEPS + 1) { beam(T.Coral, it / STEPS.toFloat()) }

    // The fish's place on this frame: where its centre is, and its scale turned by its tilt.
    private var fishX = 0f
    private var fishY = 0f
    private var fishCos = 0f
    private var fishSin = 0f

    // How many points the beam last filled holds.
    private var pointCount = 0

    // The last frame's opening, for [covers].
    private var lastScale = 1f
    private var lastLeft = 0f
    private var lastTop = 0f
    private var bellyX = 0f
    private var bellyY = 0f
    private var holeRadius = 0f
    private var holeTurn = 0f

    /**
     * Draws the frame at [motion] seconds of the picture's time, the home [opening] open (0 to [StartTimeline.OPEN]),
     * covering a [width] × [height] canvas. A fully open home draws nothing.
     */
    fun draw(canvas: Canvas, width: Float, height: Float, motion: Float, opening: Float) {
        holeRadius = 0f
        if (opening >= StartTimeline.OPEN || width <= 0f || height <= 0f) return
        val t = motion
        val o = max(0f, opening)
        val r = curve((o - 0.105f) / 0.745f)
        val s = t / 2.5f * TURN
        val swell = 0.5f - 0.5f * cos(t * 3.9f)
        val form = smooth((t - 0.58f) / 0.96f)

        // The fish's place, swinging and turning a little as it swims.
        val zoom = T.FISH_SCALE + T.FISH_SCALE_SWING * cos(s)
        val angle = T.FISH_TILT * cos(s * 0.94f)
        fishX = T.FISH_X + T.SWING_X * sin(s * 0.64f)
        fishY = T.FISH_Y + T.SWING_Y * cos(s)
        fishCos = cos(angle) * zoom
        fishSin = sin(angle) * zoom

        // The picture's space covers the canvas, centred.
        val scale = max(width / T.SCREEN_WIDTH, height / T.SCREEN_HEIGHT)
        val left = (width - T.SCREEN_WIDTH * scale) / 2f
        val top = (height - T.SCREEN_HEIGHT * scale) / 2f
        val visibleLeft = -left / scale
        val visibleTop = -top / scale
        val visibleRight = (width - left) / scale
        val visibleBottom = (height - top) / scale

        bellyX = fx(T.BELLY_X, T.BELLY_Y)
        bellyY = fy(T.BELLY_X, T.BELLY_Y)
        lastScale = scale
        lastLeft = left
        lastTop = top
        // The hole's final size reaches every corner, even along the shape's innermost edge.
        val corner = max(
            max(hypot(visibleLeft - bellyX, visibleTop - bellyY), hypot(visibleRight - bellyX, visibleTop - bellyY)),
            max(hypot(visibleLeft - bellyX, visibleBottom - bellyY), hypot(visibleRight - bellyX, visibleBottom - bellyY)),
        )
        holeRadius = max(T.HOLE_RADIUS, corner / innermost * COVER_MARGIN) * r
        holeTurn = 0.46f * r
        val opened = o > 0f && holeRadius > 0f

        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)

        // Black everywhere but in the hole, which is cut from the fill itself: the home under it shows through.
        fill.shader = null
        fill.color = background
        if (opened) {
            cookie(hole, bellyX, bellyY, holeRadius, holeTurn)
            surround.rewind()
            surround.fillType = Path.FillType.EVEN_ODD // rewind() sets it back to winding
            surround.addRect(visibleLeft, visibleTop, visibleRight, visibleBottom, Path.Direction.CW)
            surround.addPath(hole)
            canvas.drawPath(surround, fill)
        } else {
            canvas.drawRect(visibleLeft, visibleTop, visibleRight, visibleBottom, fill)
        }

        val fade = 1f - smooth((o - 0.04f) / 0.52f)
        if (fade > 0f) {
            canvas.save()
            if (opened) canvas.clipOutPath(hole)

            // The glow behind the fish, which pulses in as the beams meet.
            val x = mix(T.CROSSING_X, bellyX, form)
            val y = mix(T.CROSSING_Y, bellyY, form)
            val pulse = smooth((t - 0.26f) / 0.32f)
            val glow = pulse * (0.16f + 0.10f * swell + 0.24f * exp(-(t - 0.47f) * (t - 0.47f) / 0.024f)) * fade
            if (glow > 0f) {
                glowPaint.alpha = alpha(glow)
                val radius = mix(T.GLOW_CROSSING, T.GLOW_FORMED, form)
                canvas.withTranslation(x, y) {
                    scale(radius, radius)
                    drawCircle(0f, 0f, 1f, glowPaint)
                }
            }

            // The beams, each in its gradient, which runs from screen to fish as it forms.
            ribbon(amber, 0, t, s, form)
            beam(canvas, amberPaint, amberShaders, T.AmberFrom, T.AmberTo, form, fade)
            ribbon(coral, 2, t, s, form)
            beam(canvas, coralPaint, coralShaders, T.CoralFrom, T.CoralTo, form, fade)

            // Where they overlap, the belly's light, its glow, and the flash as they meet.
            canvas.save()
            canvas.clipPath(coral)
            canvas.translate(x, y)
            amber.offset(-x, -y)
            lightPaint.alpha = alpha(fade)
            canvas.drawPath(amber, lightPaint)
            val belly = 0.4f * swell * fade
            if (belly > 0f) {
                bellyGlowPaint.alpha = alpha(belly)
                canvas.drawPath(amber, bellyGlowPaint)
            }
            val flash = 0.82f * exp(-(t - 0.48f) * (t - 0.48f) / 0.03f) * fade
            if (flash > 1f / 255f) {
                flashPaint.color = T.Flash.toArgb()
                flashPaint.alpha = alpha(flash)
                canvas.drawPath(amber, flashPaint)
            }
            amber.offset(x, y)
            canvas.restore()

            val eye = smooth((t - 1.245f) / 0.26f)
            if (eye > 0f) {
                fill.color = background
                fill.alpha = alpha(fade)
                canvas.drawCircle(fx(T.EYE_X, T.EYE_Y), fy(T.EYE_X, T.EYE_Y), T.EYE_RADIUS * zoom * eye, fill)
            }
            canvas.restore()
        }

        // The rim around the hole, in its own gradient from the hole's top to its bottom.
        if (o > 0f) {
            val ring = T.RIM_START * smooth(o / 0.105f) * (1f - r) + T.RIM_WIDEST * sin(PI.toFloat() * r)
            if (ring > 0f) {
                val from = bellyY - holeRadius - T.RIM_FADE
                val span = 2f * (holeRadius + T.RIM_FADE)
                cookie(rim, 0f, (bellyY - from) / span, holeRadius + ring, holeTurn, yScale = 1f / span)
                rim.fillType = Path.FillType.EVEN_ODD // after the rewind, which sets it back to winding
                if (holeRadius > 0f) cookie(rim, 0f, (bellyY - from) / span, holeRadius, holeTurn, yScale = 1f / span, add = true)
                canvas.withTranslation(bellyX, from) {
                    scale(1f, span)
                    drawPath(rim, rimPaint)
                }
            }
        }
        canvas.restore()
    }

    /** The fish's point ([x], [y]), in its own units, on screen. */
    private fun fx(x: Float, y: Float) = fishX + (x - 50f) * fishCos - (y - 50f) * fishSin

    private fun fy(x: Float, y: Float) = fishY + (y - 50f) * fishCos + (x - 50f) * fishSin

    /** Whether the last frame's hole covers the canvas point ([x], [y]): the home shows there. */
    internal fun covers(x: Float, y: Float): Boolean {
        if (holeRadius <= 0f) return false
        val px = (x - lastLeft) / lastScale - bellyX
        val py = (y - lastTop) / lastScale - bellyY
        val direction = ((atan2(py, px) - holeTurn) / TURN).let { it - floor(it) } * outline.size
        val i = direction.toInt() % outline.size
        val edge = mix(outline[i], outline[(i + 1) % outline.size], direction - floor(direction))
        return hypot(px, py) < holeRadius * edge
    }

    /**
     * Fills [path] with one beam ([first] 0 for the amber, 2 for the coral): the area between its two edges, as far
     * as it has reached, each point moving from where the beams cross to the fish as it forms.
     */
    private fun ribbon(path: Path, first: Int, t: Float, s: Float, form: Float) {
        val reach = smooth((t + 0.115f - if (first == 0) 0f else 0.055f) / 0.85f)
        val tip = SAMPLES * reach
        val last = ceil(tip).toInt()
        val heads = 1f - smooth((t - 1.26f) / 0.20f)
        val curling = if (first == 2) sin(PI.toFloat() * form) else 0f
        var count = 0
        for (side in 0..1) {
            val k = first + side
            val other = first + 1 - side
            for (j in 0..last) {
                val n = if (side == 0) min(tip, j.toFloat()) else min(tip, (last - j).toFloat())
                val lo = floor(n).toInt()
                val hi = min(lo + 1, SAMPLES)
                val q = n - lo
                val x = at(large[k], lo, hi, q, 0)
                val y = at(large[k], lo, hi, q, 1)
                var px = mix(at(cross[k], lo, hi, q, 0), fx(x, y), form)
                var py = mix(at(cross[k], lo, hi, q, 1), fy(x, y), form)
                // Near the tip each edge leans halfway to the other, so the beam comes to a point; it lets go as
                // the head forms.
                val head = (1f - sin(min(1f, (tip - n) / 32f) * PI.toFloat() * 0.5f)) * heads
                if (head > 0f) {
                    val ox = at(large[other], lo, hi, q, 0)
                    val oy = at(large[other], lo, hi, q, 1)
                    px = mix(px, mix(at(cross[other], lo, hi, q, 0), fx(ox, oy), form), head * 0.5f)
                    py = mix(py, mix(at(cross[other], lo, hi, q, 1), fy(ox, oy), form), head * 0.5f)
                }
                if (curling != 0f) {
                    val curl = smooth((n - 134f) / 66f) * curling
                    py -= curl * T.CURL_Y
                    px -= curl * T.CURL_X
                }
                val roll = form * sin(s * 1.25f + n * 0.025f + first * 0.5f) * T.ROLL_SWIM * (1f - smooth(n / 150f)) +
                    (1f - form) * sin(s + n * 0.026f + first) * T.ROLL_IN
                xs[count] = px
                ys[count] = py + roll
                count++
            }
        }
        path.rewind()
        path.moveTo(xs[0], ys[0])
        for (i in 1 until count) path.lineTo(xs[i], ys[i])
        path.close()
        pointCount = count
    }

    /**
     * Draws the beam just filled into [xs] and [ys] in its gradient: the beam again in the gradient's unit space,
     * where it runs from (0, 0) to (1, 0), with the canvas moved so that space lies from [from] to [to].
     */
    private fun beam(canvas: Canvas, paint: Paint, shaders: Array<LinearGradient>, from: Anchor, to: Anchor, form: Float, fade: Float) {
        val sx = mix(from.x, fx(from.u, from.v), form)
        val sy = mix(from.y, fy(from.u, from.v), form)
        val ex = mix(to.x, fx(to.u, to.v), form)
        val ey = mix(to.y, fy(to.u, to.v), form)
        val ux = ex - sx
        val uy = ey - sy
        val length2 = ux * ux + uy * uy
        if (length2 <= 0f) return
        unit.rewind()
        for (i in 0 until pointCount) {
            val px = xs[i] - sx
            val py = ys[i] - sy
            val u = (px * ux + py * uy) / length2
            val v = (py * ux - px * uy) / length2
            if (i == 0) unit.moveTo(u, v) else unit.lineTo(u, v)
        }
        unit.close()
        paint.shader = shaders[(form * STEPS).roundToInt().coerceIn(0, STEPS)]
        paint.alpha = alpha(fade)
        val length = sqrt(length2)
        canvas.withTranslation(sx, sy) {
            rotate(atan2(uy, ux) * DEGREES)
            scale(length, length)
            drawPath(unit, paint)
        }
    }

    /**
     * Fills [path] with the Cookie12 outline around ([cx], [cy]), [radius] across at its farthest, turned by [turn]
     * radians, its heights scaled by [yScale]; [add] adds it to what the path holds.
     */
    private fun cookie(path: Path, cx: Float, cy: Float, radius: Float, turn: Float, yScale: Float = 1f, add: Boolean = false) {
        if (!add) path.rewind()
        val c = cos(turn)
        val s = sin(turn)
        for (i in outline.indices) {
            val d = radius * outline[i]
            val x = cx + d * (outlineCos[i] * c - outlineSin[i] * s)
            val y = cy + d * (outlineSin[i] * c + outlineCos[i] * s) * yScale
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private companion object {
        /** Points along each edge, after the first. */
        const val SAMPLES = 200

        /** Points per segment when an edge is first walked, before it is sampled evenly. */
        const val WALK = 48

        /** How many of the formation's gradients are made: its stops move from one to the next. */
        const val STEPS = 64

        /** How much farther than a corner the hole reaches at its end, so it never stops just short of one. */
        const val COVER_MARGIN = 1.02f

        const val TURN = (2.0 * PI).toFloat()
        const val DEGREES = (180.0 / PI).toFloat()

        fun alpha(value: Float) = (value.coerceIn(0f, 1f) * 255f).roundToInt()

        fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k

        fun smooth(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

        fun curve(x: Float) = x.coerceIn(0f, 1f).let { it * it * (2.85f - 1.85f * it) }

        fun at(line: FloatArray, lo: Int, hi: Int, q: Float, axis: Int) = mix(line[2 * lo + axis], line[2 * hi + axis], q)

        /** [chain] walked, then sampled at [SAMPLES] + 1 points evenly spaced along it, x then y. */
        fun sampled(chain: Chain): FloatArray {
            val walk = ArrayList<Float>()
            var x = chain.x
            var y = chain.y
            walk += x
            walk += y
            for (seg in chain.segments) {
                for (j in 1..WALK) {
                    val u = j / WALK.toFloat()
                    val v = 1f - u
                    if (seg.size == 4) {
                        walk += v * v * x + 2 * v * u * seg[0] + u * u * seg[2]
                        walk += v * v * y + 2 * v * u * seg[1] + u * u * seg[3]
                    } else {
                        walk += v * v * v * x + 3 * v * v * u * seg[0] + 3 * v * u * u * seg[2] + u * u * u * seg[4]
                        walk += v * v * v * y + 3 * v * v * u * seg[1] + 3 * v * u * u * seg[3] + u * u * u * seg[5]
                    }
                }
                x = seg[seg.size - 2]
                y = seg[seg.size - 1]
            }
            val points = walk.size / 2
            val arc = FloatArray(points)
            for (i in 1 until points) {
                arc[i] = arc[i - 1] + hypot(walk[2 * i] - walk[2 * i - 2], walk[2 * i + 1] - walk[2 * i - 1])
            }
            val out = FloatArray(2 * (SAMPLES + 1))
            var j = 0
            for (i in 0..SAMPLES) {
                val position = i / SAMPLES.toFloat() * arc[points - 1]
                while (j < points - 2 && arc[j + 1] < position) j++
                val q = (position - arc[j]) / (arc[j + 1] - arc[j])
                out[2 * i] = mix(walk[2 * j], walk[2 * j + 2], q)
                out[2 * i + 1] = mix(walk[2 * j + 1], walk[2 * j + 3], q)
            }
            return out
        }

        @OptIn(ExperimentalMaterial3ExpressiveApi::class)
        fun cookieOutline(): FloatArray {
            return ShapeTable.outline(MaterialShapes.Cookie12Sided)
        }

        /** The glow: bright at its centre, clear at [radius]. */
        fun glow(radius: Float) = RadialGradient(0f, 0f, radius, T.Glow.map { it.toArgb() }.toIntArray(), null, Shader.TileMode.CLAMP)

        /** [f] of the way from [a] to [b], each channel in sRGB, as the reference and the website blend them. */
        fun between(a: Color, b: Color, f: Float) = Color(mix(a.red, b.red, f), mix(a.green, b.green, f), mix(a.blue, b.blue, f))

        /** A beam's gradient [form] of the way to the fish: three tones while it crosses, four once formed. */
        fun beam(tones: List<Color>, form: Float) = LinearGradient(
            0f, 0f, 1f, 0f,
            intArrayOf(tones[0].toArgb(), tones[1].toArgb(), tones[2].toArgb(), between(tones[2], tones[3], form).toArgb()),
            floatArrayOf(0f, mix(0.5f, 1f / 3f, form), mix(1f, 2f / 3f, form), 1f),
            Shader.TileMode.CLAMP,
        )
    }
}
