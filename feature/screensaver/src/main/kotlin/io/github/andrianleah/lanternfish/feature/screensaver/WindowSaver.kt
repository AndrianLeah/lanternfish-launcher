package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.byDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.components.Chip
import io.github.andrianleah.lanternfish.designsystem.components.LiveShape
import io.github.andrianleah.lanternfish.designsystem.components.rememberSlowTurn
import kotlinx.coroutines.launch

/** The shapes the photos come in, one after the other: numbers of the app icons' shapes. */
private val WindowShapes = intArrayOf(3, 6, 1, 8, 5, 11, 4)

private const val DIGITS = 430f

/**
 * Each photo inside a shape that fills the height of the screen, beside the time in digits as large; everything else is
 * in dark tones of the photo's own colour. With each photo the shape becomes another one and goes to the other side, so
 * nothing stays where it was.
 */
@Composable
internal fun WindowSaver(show: Show, words: SaverWords) {
    val photo = show.slide.photos.first()
    val colours = saverColours(photo.tones)
    val right = show.index % 2 == 0
    val shape = remember { LiveShape(WindowShapes[show.index % WindowShapes.size]) }
    val side = remember { Animatable(if (right) 1f else 0f) }
    val swell = remember { Animatable(1f) }
    val turned = remember { Animatable(0f) }
    val turn = rememberSlowTurn(running = true, 0.035f)
    val fills = rememberFills(photo, show.index)
    LaunchedEffect(show.index) {
        launch { shape.become(WindowShapes[show.index % WindowShapes.size]) }
        launch { side.animateTo(if (right) 1f else 0f, WindowSaverTokens.Crossing) }
        if (show.index == 0) return@LaunchedEffect
        launch { turned.animateTo(turned.value + 1.4f, WindowSaverTokens.Turn) }
        swell.animateTo(1f, WindowSaverTokens.Swell, initialVelocity = -2.9f)
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val centre = Offset((650f + 620f * side.value).dp.toPx(), size.height / 2)
            val radius = WindowSaverTokens.ShapeRadius.toPx() * swell.value
            val angle = turn() + turned.value
            drawRect(colours.night.value)
            with(shape) { drawShape(centre, radius * 1.3f, -0.7f * angle, colours.nightShape.value) }
            val half = Offset(WindowSaverTokens.FrameHalfWidth.toPx(), WindowSaverTokens.FrameHalfHeight.toPx())
            val box = Rect(centre - half, Size(half.x * 2, half.y * 2))
            fills.draw { fill, alpha -> with(shape) { drawShape(centre, radius, angle, fill.shader(box), alpha) } }
        },
    ) {
        // From the left to the right of the shape, as it goes the other way.
        @Composable
        fun Modifier.beside(top: Float, inset: Float = 0f) = offset { IntOffset((1290f - 1178f * side.value + inset).dp.roundToPx(), top.dp.roundToPx()) }
        val digits = HeroType.Digits.copy(fontSize = DIGITS.sp)
        BasicText(words.hour, Modifier.beside(186f).byDigits(DIGITS.dp), style = digits, maxLines = 1, softWrap = false, color = { colours.title.value })
        BasicText(words.minute, Modifier.beside(186f + DIGITS * 0.76f).byDigits(DIGITS.dp), style = digits, maxLines = 1, softWrap = false, color = { colours.solidShape.value })
        BasicText(words.date, Modifier.beside(862f, 10f), style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false, color = { colours.onLabel.value })
        words.taken(photo)?.let { Chip(it, colours.label.value, colours.onLabel.value, Modifier.beside(932f, 10f)) }
    }
}

/** The photo on screen and the one that went, whose places they take with a fade. */
internal class Fills(first: ImageBitmap) {
    private var photo = first
    private var last by mutableStateOf<PhotoFill?>(null)
    private var now by mutableStateOf(PhotoFill(first))
    private val fade = Animatable(1f)

    suspend fun change(to: ImageBitmap) {
        if (to === photo) return
        photo = to
        // Before the new one is there at all: it must not show whole for a frame.
        fade.snapTo(0f)
        last = now
        now = PhotoFill(to)
        fade.animateTo(1f, tween(FADE_MS, easing = LinearEasing))
        // The photo that went is let go: it is several megabytes.
        last = null
    }

    inline fun draw(one: (PhotoFill, alpha: Float) -> Unit) {
        val arrived = fade.value
        last?.let { one(it, 1f) }
        one(now, if (last == null) 1f else arrived)
    }

    companion object {
        const val FADE_MS = 900
    }
}

/** [Fills] that go to [photo] when it changes; [change] tells one change from the next. */
@Composable
internal fun rememberFills(photo: LoadedPhoto, change: Any): Fills {
    val fills = remember { Fills(photo.bitmap) }
    LaunchedEffect(photo, change) { fills.change(photo.bitmap) }
    return fills
}
