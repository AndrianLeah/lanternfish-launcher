package io.github.andrianleah.lanternfish.feature.screensaver

import io.github.andrianleah.lanternfish.designsystem.byDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.components.Chip
import io.github.andrianleah.lanternfish.designsystem.components.LiveShape
import io.github.andrianleah.lanternfish.designsystem.components.rememberSlowTurn
import kotlinx.coroutines.launch

/** The clock's shapes: those whose hollows leave room for any time, however they are turned. */
internal val OpeningShapes = intArrayOf(4, 6, 3, 7, 2, 10, 1)

/** How large the clock is: its shape, and the digits on it. */
internal const val BADGE = 226f
internal const val BADGE_DIGITS = 132f

/** How long a photo takes to open over the one before it, and how far ahead of it the wave of its colour goes. */
internal const val OPENING_MS = 1_900
private const val WAVE_AHEAD = 0.085f

/** Over the whole slide a photo grows by this much, and drifts by this share of the width. */
private const val ZOOM = 0.08f
private const val DRIFT = 0.02f

/** How much of a slide is the photos of a pair, or a portrait, on their own: they come in once their colour is there. */
private const val PORTRAITS_AFTER = 0.5f

/**
 * Each photo fills the screen; the next one opens over it out of the clock's shape, behind a wave of its own colour. The
 * clock then goes to the other side, so that it never stays in one place. Without captions there is no clock, and the
 * photos open from the corner.
 */
@Composable
internal fun OpeningSaver(show: Show, words: SaverWords, captions: Boolean, slideMs: Int) {
    val slide = show.slide
    val tones = slide.photos.first().tones
    val colours = saverColours(tones)
    val left = show.index % 2 == 0
    var before by remember { mutableStateOf<Opened?>(null) }
    var now by remember { mutableStateOf(Opened(slide, show.index)) }
    val shape = remember { LiveShape(OpeningShapes[show.index % OpeningShapes.size]) }
    val hole = remember { LiveShape(OpeningShapes[show.index % OpeningShapes.size]) }
    val open = remember { Animatable(1f) }
    val swell = remember { Animatable(1f) }
    val side = remember { Animatable(if (left) 0f else 1f) }
    var from by remember { mutableFloatStateOf(0f) }
    val zoom = remember { Animatable(0f) }
    val turn = rememberSlowTurn(running = true, 0.06f)
    LaunchedEffect(show.index) {
        val next = OpeningShapes[show.index % OpeningShapes.size]
        if (show.index > 0) {
            before = now
            now = Opened(slide, show.index)
            from = side.value
            before?.zoom = zoom.value
            open.snapTo(0f)
            launch { hole.become(next) }
            launch {
                open.animateTo(1f, tween(OPENING_MS, easing = LinearEasing))
                before = null
            }
            launch { swell.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 120f), initialVelocity = 4f) }
        }
        launch { shape.become(next) }
        launch { side.animateTo(if (left) 0f else 1f, spring(dampingRatio = 0.8f, stiffness = 36f)) }
        zoom.snapTo(0f)
        zoom.animateTo(1f, tween(slideMs + OPENING_MS, easing = LinearEasing))
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val screen = Rect(Offset.Zero, size)
            val opened = open.value
            val old = before
            if (old != null && opened < 1f) {
                val arrived = EaseInOutCubic.transform(opened)
                drawSlide(old, screen, old.zoom)
                val centre = badgeAt(from, captions)
                // Farther than the farthest corner, even for the hollows of the shape.
                val reach = 2_900.dp.toPx()
                val start = if (captions) 60.dp.toPx() else 0f
                val wave = EaseInOutCubic.transform((opened + WAVE_AHEAD).coerceAtMost(1f))
                with(hole) { drawShape(centre, start + wave * reach, 0.8f * opened, tones.solid) }
                drawSlide(now, screen, zoom.value, Opening(hole, centre, arrived * reach, 0.8f * opened, arrived))
            } else {
                drawSlide(now, screen, zoom.value)
            }
            if (captions) {
                drawRect(shade(side.value))
                with(shape) { drawShape(badgeAt(side.value, true), BADGE.dp.toPx() * swell.value, turn(), colours.solid.value) }
            }
        },
    ) {
        if (captions) {
            BasicText(
                words.time,
                Modifier.offset { IntOffset((lerp(292f, 1628f, side.value) - 210f).dp.roundToPx(), (806f - BADGE_DIGITS * LauncherType.DIGIT_HEIGHT / 2).dp.roundToPx()) }.width(420.dp).byDigits(BADGE_DIGITS.dp),
                style = LauncherType.Digits.copy(fontSize = BADGE_DIGITS.sp, lineHeight = BADGE_DIGITS.sp, textAlign = TextAlign.Center),
                maxLines = 1,
                softWrap = false,
                color = { colours.ink.value },
            )
            // The words beside it go out on one side and come in on the other, as the clock passes the middle.
            val under = slide.photos.firstNotNullOfOrNull { words.taken(it) }
            for (end in listOf(false, true)) {
                Column(
                    Modifier
                        .align(if (end) Alignment.BottomEnd else Alignment.BottomStart)
                        .padding(horizontal = 556.dp)
                        .padding(bottom = if (under == null) 250.dp else 206.dp)
                        .graphicsLayer {
                            val here = if (end) side.value else 1f - side.value
                            alpha = (here * 4f - 3f).coerceIn(0f, 1f)
                        },
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = if (end) Alignment.End else Alignment.Start,
                ) {
                    BasicText(words.date, style = LauncherType.SaverDate, maxLines = 1, color = { Color.White })
                    if (under != null) Chip(under, colours.label.value, colours.onLabel.value)
                }
            }
        }
    }
}

/** A slide as it is drawn, with how far its [zoom] had gone when the next one began to open over it. */
private class Opened(val slide: LoadedSlide, index: Int) {
    /** Which way a photo that fills the screen drifts. */
    val drift = if (index % 2 == 0) DRIFT else -DRIFT
    val fills = slide.photos.map { PhotoFill(it.bitmap) }
    var zoom = 0f
}

private fun DrawScope.badgeAt(side: Float, captions: Boolean): Offset {
    val x = lerp(292f, 1628f, side)
    return if (captions) Offset(x.dp.toPx(), 806.dp.toPx()) else Offset(if (side < 0.5f) 0f else size.width, size.height)
}

private fun DrawScope.shade(side: Float): Brush {
    val corner = Offset(size.width * side, size.height * 1.08f)
    return Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent), corner, size.width * 0.72f)
}

/** The hole a slide opens through, [arrived] of the way. */
private class Opening(val shape: LiveShape, val centre: Offset, val radius: Float, val turned: Float, val arrived: Float)

/** Draws [opened] over [screen], or through [hole] while it opens. */
private fun DrawScope.drawSlide(opened: Opened, screen: Rect, zoom: Float, hole: Opening? = null) {
    val photos = opened.slide.photos
    if (photos.size == 1 && !photos[0].isPortrait) {
        val scale = 1f + ZOOM * zoom
        val drift = Offset(opened.drift * zoom * size.width, 0f)
        if (hole == null) drawRect(opened.fills[0].over(screen, scale, drift))
        else with(hole.shape) { drawShape(hole.centre, hole.radius, hole.turned, opened.fills[0].shader(screen, scale, drift)) }
        return
    }
    val tones = photos[0].tones
    if (hole == null) drawRect(tones.night) else with(hole.shape) { drawShape(hole.centre, hole.radius, hole.turned, tones.night) }
    val here = if (hole == null) 1f else ((hole.arrived - PORTRAITS_AFTER) / (1f - PORTRAITS_AFTER)).coerceIn(0f, 1f)
    if (here <= 0f) return
    val xs = if (photos.size == 1) floatArrayOf(600f) else floatArrayOf(220f, 980f)
    photos.forEachIndexed { i, _ ->
        val rise = 60.dp.toPx() * (1f - here)
        val box = Rect(Offset(xs[i].dp.toPx(), 60.dp.toPx() + rise), Size(720.dp.toPx(), 960.dp.toPx()))
        drawRoundRect(opened.fills[i].over(box, 1f + ZOOM / 2 * zoom), box.topLeft, box.size, CornerRadius(72.dp.toPx()), here)
    }
}
