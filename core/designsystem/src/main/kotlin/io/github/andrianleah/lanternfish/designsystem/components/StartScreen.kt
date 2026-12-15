package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

const val START_SCREEN_TAG = "start"

/** How long the start screen takes to open the home, in seconds, once it is asked to. */
const val START_OPENING_SECONDS = 0.85f

/** The logo's side: 102.4 dp on a TV's 960 dp wide screen, as in `start_window`, is this on the 1920 px design. */
private val LogoSize = 204.8.dp

/** The light at the end of the lure in `ic_start`, whose side is 24 units, and its amber. */
private val Lure = Offset(19.4f, 9f)
private const val LIGHT_UNITS = 2.6f
private const val LOGO_UNITS = 24f
private val LureLight = Color(0xFFFFD27A)

/** How long the light keeps each of its shapes, in seconds, and how far it turns with each, in degrees. */
private const val SHAPE_SECONDS = 0.62f
private const val SHAPE_TURN = 52f

/** The opening: the light first draws in, then grows; the ring at its widest, in design px. */
private const val DRAW_IN_SECONDS = 0.16f
private const val GROW_FROM_SECONDS = 0.13f
private val RingWidth = 74.dp

/** The opening shape's radius at its shallowest, as a part of the one at its deepest: the hole must clear the corners. */
private const val SHALLOWEST = 0.84f

/**
 * What shows while the home loads: the lanternfish, swimming in place, its light springing from one Material shape into
 * the next. It starts still, in the very place where the window's theme (`start_window`) has drawn it since the launcher
 * was opened, so the two look like one. [opening] is how many seconds ago the home was ready, 0 until then: the light
 * grows into a ring, and opens the home, which is under this screen, through a hole in its own shape.
 */
@Composable
fun StartScreen(modifier: Modifier = Modifier, opening: () -> Float = { 0f }) {
    val logo = painterResource(R.drawable.ic_start)
    val shapes = remember { StartShapes() }
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { seconds = (it - start) / 1000f }
    }
    Canvas(modifier.fillMaxSize().testTag(START_SCREEN_TAG)) { start(logo, shapes, seconds, opening()) }
}

/** The light's shapes, made once: from each of the loading ones to the next, and from each to the opening one. */
private class StartShapes {
    private val loading = IconShapes.loading
    val next = loading.indices.map { Morph(loading[it], loading[(it + 1) % loading.size]) }
    val open = loading.map { Morph(it, IconShapes.opening) }
}

private fun DrawScope.start(logo: Painter, shapes: StartShapes, seconds: Float, opening: Float) {
    val unit = LogoSize.toPx() / LOGO_UNITS
    val awake = smooth(seconds / 0.5f)
    val wave = sin(seconds / 2.4f * 2f * PI.toFloat()) * awake
    val away = smooth(opening / 0.5f)
    val grow = easeInOut((opening - GROW_FROM_SECONDS) / (START_OPENING_SECONDS - GROW_FROM_SECONDS))

    // The fish swims around the middle, and drifts back as its light leaves.
    val sway = Offset(0f, -10.dp.toPx() * wave + 16.dp.toPx() * away)
    val tilt = -3.4f * wave + 6f * away
    val light = rotated(center + (Lure - Offset(12f, 12f)) * unit, tilt, around = center) + sway

    // The light: a spring into each shape, and a turn with it.
    val step = (seconds / SHAPE_SECONDS).toInt()
    val spring = spring(seconds / SHAPE_SECONDS - step)
    val index = step % shapes.next.size
    val turn = (step + spring) * SHAPE_TURN * awake
    val drawIn = if (opening < DRAW_IN_SECONDS) 1f - 0.26f * sin(opening / DRAW_IN_SECONDS * PI.toFloat() / 2f) else 0.74f
    val size = LIGHT_UNITS * unit * (1f + 0.62f * awake)

    val hole = Path()
    val radius = hypot(light.x, this.size.height - light.y).coerceAtLeast(hypot(light.x, light.y)) / SHALLOWEST * grow
    val spin = turn + 62f * grow
    if (grow > 0f) hole.add(shapes.open[(index + 1) % shapes.open.size], smooth(opening / 0.25f), matrix(light, radius, spin))

    // Black everywhere but in the hole, which is cut from the fill itself: no layer, so nothing to blend.
    drawPath(
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, this@start.size))
            addPath(hole)
        },
        LauncherColors.Background,
    )
    val side = LogoSize.toPx()
    val glow = side * 0.62f + radius * 1.25f
    val strength = 0.34f * awake * (1f - grow)
    val fading = 1f - smooth((opening - 0.25f) / 0.3f)
    clipPath(hole, ClipOp.Difference) {
        if (strength > 0f) {
            drawCircle(
                Brush.radialGradient(
                    0f to LureLight.copy(alpha = strength),
                    0.4f to LureLight.copy(alpha = strength * 0.3f),
                    1f to LureLight.copy(alpha = 0f),
                    center = light,
                    radius = glow,
                ),
                glow,
                light,
            )
        }
        if (fading > 0f) {
            withTransform({
                translate(sway.x, sway.y)
                rotate(tilt, center)
                (1f - 0.10f * away).let { scale(it, it, center) }
                translate(center.x - side / 2f, center.y - side / 2f)
            }) {
                with(logo) { draw(Size(side, side), alpha = fading) }
            }
        }
    }

    val ring = size * drawIn * (1f - grow) + RingWidth.toPx() * sin(grow * PI.toFloat())
    if (grow < 1f && ring > 0f) {
        val shape = Path().apply { fillType = PathFillType.EvenOdd }
        if (grow > 0f) {
            shape.add(shapes.open[(index + 1) % shapes.open.size], smooth(opening / 0.25f), matrix(light, radius + ring, spin))
            shape.addPath(hole)
        } else {
            shape.add(shapes.next[index], spring, matrix(light, ring, turn))
        }
        drawPath(shape, LureLight)
    }
}

/** From the unit square to a shape of [radius] around [centre], turned by [degrees]. */
private fun matrix(centre: Offset, radius: Float, degrees: Float) = Matrix().apply {
    translate(centre.x, centre.y)
    rotateZ(degrees)
    scale(radius * 2f, radius * 2f)
    translate(-0.5f, -0.5f)
}

private fun rotated(point: Offset, degrees: Float, around: Offset): Offset {
    val a = degrees * PI.toFloat() / 180f
    val d = point - around
    return around + Offset(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a))
}

private fun smooth(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

private fun easeInOut(x: Float) = x.coerceIn(0f, 1f).let {
    if (it < 0.5f) 4f * it * it * it else 1f - (2f - 2f * it) * (2f - 2f * it) * (2f - 2f * it) / 2f
}

/** A spring from 0 to 1 that goes a little past it: [x] is the time, at rest a little after 1. */
private fun spring(x: Float) = if (x <= 0f) 0f else 1f - exp(-6.2f * x) * cos(7.5f * x)
