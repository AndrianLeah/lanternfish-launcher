package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.material3.MaterialTheme
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.byDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.core.screensaver.BurnInGuard
import io.github.andrianleah.lanternfish.designsystem.color
import io.github.andrianleah.lanternfish.designsystem.components.LiveShape
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Ember = Hue(0.045f, 0.0779f)
private val Line = Ember.color(0.24f, 0.8f)
private val Digits = Ember.color(0.5f)
private val Date = Ember.color(0.4f, 0.8f)

internal val NightShapes = intArrayOf(3, 6, 1, 2, 5, 8)
private const val STROKE = 16f

/**
 * The clock on its own, for the night and for when there are no photos: warm and dim on black, as a large light in a dark
 * room and on an OLED must be. The seconds go round a shape, once a second and with nothing drawn between; with each
 * minute it becomes another shape, and everything moves a little.
 */
@Composable
internal fun NightClock(time: ZonedDateTime, words: SaverWords, now: () -> ZonedDateTime) {
    val clock by rememberUpdatedState(now)
    val second by produceState(clock().second) {
        while (true) {
            val t = clock()
            value = t.second
            delay(1_000L - t.nano / 1_000_000)
        }
    }
    val minute = time.toEpochSecond() / 60
    val kind = NightShapes[Math.floorMod(minute, NightShapes.size.toLong()).toInt()]
    val shape = remember { LiveShape(kind) }
    val (dx, dy) = BurnInGuard.clockOffset(minute)
    val x = remember { Animatable(dx.toFloat()) }
    val y = remember { Animatable(dy.toFloat()) }
    LaunchedEffect(minute) {
        launch { shape.become(kind) }
        launch { x.animateTo(dx.toFloat(), tween(DRIFT_MS)) }
        y.animateTo(dy.toFloat(), tween(DRIFT_MS))
    }
    Box(
        Modifier.fillMaxSize().testTag(ScreensaverTags.CLOCK).drawBehind {
            val centre = center + Offset(x.value.dp.toPx(), y.value.dp.toPx())
            with(shape) {
                drawOutline(centre, NIGHT_RING.dp.toPx(), -QUARTER, Line, STROKE.dp.toPx())
                drawOutline(centre, NIGHT_RING.dp.toPx(), -QUARTER, Digits, STROKE.dp.toPx(), part = (second + 1) / 60f)
            }
        },
    ) {
        val middle = HeroType.NightDigits.copy(textAlign = TextAlign.Center)
        BasicText(
            words.time,
            Modifier.fillMaxWidth().offset { IntOffset(x.value.dp.roundToPx(), (420f + y.value).dp.roundToPx()) }.byDigits(NIGHT_DIGITS.dp),
            style = middle,
            maxLines = 1,
            color = { Digits },
        )
        BasicText(
            words.date,
            Modifier.fillMaxWidth().offset { IntOffset(x.value.dp.roundToPx(), (648f + y.value).dp.roundToPx()) },
            style = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            color = { Date },
        )
    }
}

private const val DRIFT_MS = 4_000

/** How large the shape is, and the digits in it: each of its shapes has room for any time. */
internal const val NIGHT_RING = 470f
internal const val NIGHT_DIGITS = 250f

/** A quarter of a turn: the seconds start at the top. */
private const val QUARTER = 1.5707964f
