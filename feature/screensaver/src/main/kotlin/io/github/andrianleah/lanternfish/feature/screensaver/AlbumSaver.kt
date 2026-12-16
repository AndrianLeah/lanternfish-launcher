package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.material3.MaterialTheme
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.NeutralColorScheme
import io.github.andrianleah.lanternfish.designsystem.components.fading
import io.github.andrianleah.lanternfish.designsystem.byDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.components.LiveShape
import io.github.andrianleah.lanternfish.designsystem.components.rememberSlowTurn
import kotlinx.coroutines.launch

/** Where a tile of the album is, in the design's pixels, and how round its corners are. */
private class Tile(val x: Float, val y: Float, val w: Float, val h: Float, val corner: Float = AlbumSaverTokens.TileCorner.value)

/** The album's three arrangements: each of its frames, then the clock. They come one after the other. */
private val Arrangements = listOf(
    listOf(Tile(48f, 48f, 1080f, 984f), Tile(1148f, 48f, 370f, 984f, 185f), Tile(1538f, 48f, 334f, 482f), Tile(1538f, 550f, 334f, 482f)),
    listOf(Tile(720f, 48f, 1152f, 640f), Tile(48f, 48f, 652f, 984f), Tile(720f, 708f, 430f, 324f), Tile(1170f, 708f, 702f, 324f, 162f)),
    listOf(Tile(48f, 406f, 1330f, 626f), Tile(1398f, 48f, 474f, 984f, 185f), Tile(48f, 48f, 430f, 338f), Tile(498f, 48f, 880f, 338f, 169f)),
)

private val AlbumShapes = intArrayOf(6, 8, 3, 11, 1)

/** The digits are measured once at this size, and scaled to their tile: stacked in a tall one, on a line in a wide one. */
private const val DIGITS = 230f
private val DigitSizes = floatArrayOf(208f, 216f, 248f)

/** A tile on its way from one arrangement to the next; the tiles do not all go at the same pace. */
private class MovingTile(at: Tile) {
    private val values = floatArrayOf(at.x, at.y, at.w, at.h, at.corner).map { Animatable(it) }

    suspend fun goTo(tile: Tile) = kotlinx.coroutines.coroutineScope {
        floatArrayOf(tile.x, tile.y, tile.w, tile.h, tile.corner).forEachIndexed { i, to ->
            launch { values[i].animateTo(to, AlbumSaverTokens.tileSpring(i)) }
        }
    }

    fun rect(density: Density): Rect = with(density) {
        val left = values[0].value.dp.toPx()
        val top = values[1].value.dp.toPx()
        Rect(left, top, left + values[2].value.dp.toPx(), top + values[3].value.dp.toPx())
    }

    fun corner(density: Density): Float = with(density) { values[4].value.coerceAtLeast(0f).dp.toPx() }
}

/**
 * Three photos at once and the clock, as tiles that rearrange with every change: a wide frame, a tall one where portrait
 * photos have their place, and one cut to a shape. The clock and the shape's tile take the wide photo's colour.
 */
@Composable
internal fun AlbumSaver(show: Show, words: SaverWords) {
    val at = show.index % Arrangements.size
    val photos = show.slide.photos
    val colours = saverColours(photos[0].tones)
    val tiles = remember { Arrangements[at].map(::MovingTile) }
    val fills = AlbumFrame.entries.map { rememberFills(photos[it.ordinal], photos[it.ordinal]) }
    val shape = remember { LiveShape(AlbumShapes[show.index % AlbumShapes.size]) }
    val digits = remember { Animatable(DigitSizes[at]) }
    val turn = rememberSlowTurn(running = true, 0.05f)
    LaunchedEffect(show.index) {
        tiles.forEachIndexed { i, tile -> launch { tile.goTo(Arrangements[at][i]) } }
        launch { shape.become(AlbumShapes[show.index % AlbumShapes.size]) }
        digits.animateTo(DigitSizes[at], AlbumSaverTokens.DigitsSpring)
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(NeutralColorScheme.background)
            for (frame in listOf(AlbumFrame.WIDE, AlbumFrame.TALL)) {
                val box = tiles[frame.ordinal].rect(this)
                val corner = CornerRadius(tiles[frame.ordinal].corner(this).coerceAtMost(minOf(box.width, box.height) / 2))
                fills[frame.ordinal].draw { fill, alpha -> drawRoundRect(fill.over(box, 1.03f), box.topLeft, box.size, corner, alpha) }
            }
            val held = tiles[AlbumFrame.SHAPE.ordinal].rect(this)
            drawRoundRect(colours.label.value, held.topLeft, held.size, CornerRadius(tiles[AlbumFrame.SHAPE.ordinal].corner(this)))
            val radius = (minOf(held.width, held.height) / 2 - AlbumSaverTokens.ShapeInset.toPx()).coerceAtLeast(0f)
            fills[AlbumFrame.SHAPE.ordinal].draw { fill, alpha ->
                with(shape) { drawShape(held.center, radius, turn(), fill.shader(Rect(held.center, radius)), alpha) }
            }
            val clock = tiles.last().rect(this)
            drawRoundRect(colours.solid.value, clock.topLeft, clock.size, CornerRadius(tiles.last().corner(this).coerceAtMost(minOf(clock.width, clock.height) / 2)))
        },
    ) {
        val tall = at == 0
        // The words have changed for the next arrangement, and their tile is still on its way: they come in once it has
        // room for them.
        val room: Density.() -> Float = {
            val clock = tiles.last().rect(this)
            val size = digits.value.dp.toPx()
            val filled = if (tall) clock.height / (size * 2.1f) else clock.width / (size * 2.75f)
            ((filled - 0.88f) / 0.1f).coerceIn(0f, 1f)
        }
        BasicText(
            if (tall) "${words.hour}\n${words.minute}" else words.time,
            Modifier
                .offset {
                    val clock = tiles.last().rect(this)
                    val size = digits.value.dp.toPx()
                    val left = (if (tall) AlbumSaverTokens.TallDigitsStart else AlbumSaverTokens.WideDigitsStart).toPx()
                    val top = if (tall) AlbumSaverTokens.TallDigitsTop.toPx()
                    else clock.height / 2 - size * HeroType.DIGIT_HEIGHT / 2 - AlbumSaverTokens.WideDigitsLift.toPx()
                    IntOffset((clock.left + left).toInt(), (clock.top + top).toInt())
                }
                .fading({ room() }) {
                    scaleX = digits.value / DIGITS
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .byDigits(DIGITS.dp),
            style = HeroType.Digits.copy(fontSize = DIGITS.sp),
            softWrap = false,
            color = { colours.ink.value },
        )
        BasicText(
            words.date,
            Modifier.offset {
                val clock = tiles.last().rect(this)
                val start = if (tall) AlbumSaverTokens.TallDateStart else AlbumSaverTokens.WideDateStart
                val bottom = if (tall) AlbumSaverTokens.TallDateBottom else AlbumSaverTokens.WideDateBottom
                IntOffset((clock.left + start.toPx()).toInt(), (clock.bottom - bottom.toPx()).toInt())
            }.fading({ room() }),
            style = if (tall) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLargeEmphasized,
            maxLines = 1,
            softWrap = false,
            color = { colours.ink.value },
        )
    }
}
