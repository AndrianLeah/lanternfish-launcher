package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.cos
import kotlin.math.exp

/**
 * How the home comes in once the launcher has started: each app rises into its place with a spring, one shortly after
 * the other, while the clock and the toolbar fade in. [clock] tells the time since it began, which may be negative. It
 * moves only how things are drawn: they have their places, and the focus, from the first frame.
 */
// Its modifiers read this entrance's own clock, so they are its members rather than extensions of Modifier.
@Suppress("ModifierFactoryExtensionFunction")
internal class Entrance(private val clock: EntranceClock) {
    /** The item at [index] of the row or the grid. */
    fun item(index: Int): Modifier = Modifier.graphicsLayer {
        // Past the screen's edge there is nothing to wait for.
        val t = clock.seconds() - FIRST_SECONDS - index.coerceAtMost(LAST_INDEX) * BETWEEN_SECONDS
        val p = if (t <= 0f) 0f else 1f - exp(-7.1f * t) * cos(8.6f * t)
        alpha = (t / FADE_SECONDS).coerceIn(0f, 1f)
        translationY = RISE.toPx() * (1f - p)
        scaleX = 0.86f + 0.14f * p
        scaleY = scaleX
    }

    /** The clock and the toolbar. */
    fun frame(): Modifier = Modifier.graphicsLayer { alpha = (clock.seconds() / 0.4f).coerceIn(0f, 1f) }

    companion object {
        private const val FIRST_SECONDS = 0.1f
        private const val BETWEEN_SECONDS = 0.045f
        private const val FADE_SECONDS = 0.2f
        private const val LAST_INDEX = 10
        private val RISE = HomeScreenTokens.EntranceRise

        /** When the last item is at rest. */
        const val SECONDS = 1.4f
    }
}

/** The time since the entrance began, in seconds: a plain float, read on every frame without boxing. */
internal fun interface EntranceClock {
    fun seconds(): Float
}

/** [entrance]'s motion for the item at [index]; nothing at all when the home is simply there. */
internal fun Modifier.entering(entrance: Entrance?, index: Int) = if (entrance == null) this else then(entrance.item(index))
