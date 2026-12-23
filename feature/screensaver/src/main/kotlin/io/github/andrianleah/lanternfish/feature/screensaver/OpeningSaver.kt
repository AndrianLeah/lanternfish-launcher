package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.NeutralColorScheme
import io.github.andrianleah.lanternfish.designsystem.byDigits
import io.github.andrianleah.lanternfish.designsystem.components.Chip
import io.github.andrianleah.lanternfish.designsystem.components.LiveShape
import io.github.andrianleah.lanternfish.designsystem.components.rememberSlowTime
import io.github.andrianleah.lanternfish.designsystem.sceneColours
import kotlinx.coroutines.launch

/** The clock's shapes: those whose hollows leave room for any time, however they are turned. */
internal val OpeningShapes = intArrayOf(4, 6, 3, 7, 2, 10, 1)

/** How far ahead of an opening photo the wave of its colour goes. */
private const val WAVE_AHEAD = 0.085f

/**
 * Over the whole slide a photo grows by this much, and drifts by this share of the width. It moves on every second
 * frame, with the clock's turn, which at its speed looks the same.
 */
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
    val colours = sceneColours(tones, ScreensaverTokens.sceneFade())
    val left = show.index % 2 == 0
    var before by remember { mutableStateOf<Opened?>(null) }
    var now by remember { mutableStateOf(Opened(slide, show.index)) }
    val shape = remember { LiveShape(OpeningShapes[show.index % OpeningShapes.size]) }
    val hole = remember { LiveShape(OpeningShapes[show.index % OpeningShapes.size]) }
    val open = remember { Animatable(1f) }
    val swell = remember { Animatable(1f) }
    val side = remember { Animatable(if (left) 0f else 1f) }
    var from by remember { mutableFloatStateOf(0f) }
    // The badge's turn and the photo's zoom come from one slow time, so the two move on the same frames.
    val time = rememberSlowTime(running = true)
    var zoomFrom by remember { mutableDoubleStateOf(0.0) }
    val zoomLength = (slideMs + OpeningSaverTokens.OPENING_MS) / 1000f
    val zoom = { time.since(zoomFrom, zoomLength) }
    LaunchedEffect(show.index) {
        val next = OpeningShapes[show.index % OpeningShapes.size]
        if (show.index > 0) {
            before = now
            now = Opened(slide, show.index)
            from = side.value
            before?.zoom = zoom()
            open.snapTo(0f)
            launch { hole.become(next) }
            launch {
                open.animateTo(1f, OpeningSaverTokens.Opening)
                before = null
            }
            launch { swell.animateTo(1f, OpeningSaverTokens.BadgeSwell, initialVelocity = 4f) }
        }
        launch { shape.become(next) }
        launch { side.animateTo(if (left) 0f else 1f, OpeningSaverTokens.Crossing) }
        zoomFrom = time.now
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
                val reach = OpeningSaverTokens.HoleReach.toPx()
                val start = if (captions) OpeningSaverTokens.HoleStart.toPx() else 0f
                val wave = EaseInOutCubic.transform((opened + WAVE_AHEAD).coerceAtMost(1f))
                with(hole) { drawShape(centre, start + wave * reach, 0.8f * opened, tones.colors.primary) }
                drawSlide(now, screen, zoom(), Opening(hole, centre, arrived * reach, 0.8f * opened, arrived))
            } else {
                drawSlide(now, screen, zoom())
            }
            if (captions) {
                drawRect(shade(side.value))
                with(shape) { drawShape(badgeAt(side.value, true), OpeningSaverTokens.Badge.toPx() * swell.value, time.turn(OpeningSaverTokens.BADGE_TURN), colours.solid.value) }
            }
        },
    ) {
        if (captions) {
            BasicText(
                words.time,
                Modifier.offset {
                    val digits = OpeningSaverTokens.BadgeDigits.value.dp
                    val x = lerp(OpeningSaverTokens.BadgeLeft, OpeningSaverTokens.BadgeRight, side.value) - OpeningSaverTokens.BadgeDigitsWidth / 2
                    IntOffset(x.roundToPx(), (OpeningSaverTokens.BadgeY - digits * HeroType.DIGIT_HEIGHT / 2).roundToPx())
                }
                    .width(OpeningSaverTokens.BadgeDigitsWidth).byDigits(OpeningSaverTokens.BadgeDigits.value.dp),
                style = HeroType.Digits.copy(
                    fontSize = OpeningSaverTokens.BadgeDigits,
                    lineHeight = OpeningSaverTokens.BadgeDigits,
                    textAlign = TextAlign.Center,
                ),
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
                        .padding(horizontal = OpeningSaverTokens.CaptionSide)
                        .padding(bottom = if (under == null) OpeningSaverTokens.CaptionBottom else OpeningSaverTokens.CaptionBottomWithChip)
                        .graphicsLayer {
                            val here = if (end) side.value else 1f - side.value
                            alpha = (here * 4f - 3f).coerceIn(0f, 1f)
                        },
                    verticalArrangement = Arrangement.spacedBy(OpeningSaverTokens.CaptionGap),
                    horizontalAlignment = if (end) Alignment.End else Alignment.Start,
                ) {
                    BasicText(words.date, style = MaterialTheme.typography.titleMedium, maxLines = 1, color = { OpeningSaverTokens.Caption })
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
    val x = lerp(OpeningSaverTokens.BadgeLeft, OpeningSaverTokens.BadgeRight, side)
    return if (captions) Offset(x.toPx(), OpeningSaverTokens.BadgeY.toPx()) else Offset(if (side < 0.5f) 0f else size.width, size.height)
}

private fun DrawScope.shade(side: Float): Brush {
    val corner = Offset(size.width * side, size.height * 1.08f)
    val shade = NeutralColorScheme.scrim.copy(alpha = OpeningSaverTokens.CORNER_SHADE_ALPHA)
    return Brush.radialGradient(listOf(shade, Color.Transparent), corner, size.width * 0.72f)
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
    val night = tones.colors.surface
    if (hole == null) drawRect(night) else with(hole.shape) { drawShape(hole.centre, hole.radius, hole.turned, night) }
    val here = if (hole == null) 1f else ((hole.arrived - PORTRAITS_AFTER) / (1f - PORTRAITS_AFTER)).coerceIn(0f, 1f)
    if (here <= 0f) return
    val xs = if (photos.size == 1) listOf(OpeningSaverTokens.PortraitStart) else OpeningSaverTokens.PairStarts
    photos.forEachIndexed { i, _ ->
        val rise = OpeningSaverTokens.PortraitRise.toPx() * (1f - here)
        val top = OpeningSaverTokens.PortraitTop.toPx() + rise
        val box = Rect(Offset(xs[i].toPx(), top), Size(OpeningSaverTokens.PortraitWidth.toPx(), OpeningSaverTokens.PortraitHeight.toPx()))
        val corner = CornerRadius(OpeningSaverTokens.PortraitCorner.toPx())
        drawRoundRect(opened.fills[i].over(box, 1f + ZOOM / 2 * zoom), box.topLeft, box.size, corner, here)
    }
}
