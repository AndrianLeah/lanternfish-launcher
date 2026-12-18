package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.andrianleah.lanternfish.designsystem.components.StartFrame
import io.github.andrianleah.lanternfish.designsystem.components.StartTimeline

/**
 * The start's one clock: the milliseconds since the start screen's first frame ([StartTimeline]), from which the
 * picture's motion, the reveal and the home's entrance are all read. Its values are snapshot state read as things are
 * drawn, so a frame of the start composes nothing again.
 *
 * [loaded]: the home is there from the first frame, on the way back from another screen, and there is no start.
 * [still]: the device's animations are off; the start screen shows the fish settled, and leaves as soon as the home is
 * drawn, without a reveal or an entrance. [holdMillis]: how long the first frame stands before the beams move on
 * ([StartTimeline.STARTING_WINDOW_MILLIS]).
 */
@Stable
internal class StartClock(private val loaded: Boolean, still: Boolean, private val holdMillis: Float = 0f) : StartFrame {
    /** The first frame's time, once there has been one. */
    private var origin = NO_FRAME
    private var elapsed by mutableFloatStateOf(0f)

    /** When the home first drew, on this clock; NaN until it has. */
    private var homeDrawn by mutableFloatStateOf(Float.NaN)

    /** When the reveal starts, boxed once: reading it on every frame allocates nothing. */
    private var reveal: Float? = null

    var still by mutableStateOf(still)

    private val revealStart: Float?
        get() = if (homeDrawn.isNaN()) null else reveal

    /** The picture's motion time, in seconds. */
    override val motion: Float
        get() = if (still) StartTimeline.SETTLED_MOTION else StartTimeline.motion(elapsed)

    /** How far the reveal has opened the home, on the picture's scale. */
    override val opening: Float
        get() = if (still) 0f else StartTimeline.opening(elapsed, revealStart)

    /** Whether the start screen has anything left to show. */
    val showsStart: Boolean
        get() = when {
            loaded -> false
            still -> homeDrawn.isNaN()
            else -> !StartTimeline.isOpen(elapsed, revealStart)
        }

    /** Whether the home has begun to show: the launcher is ready for use. */
    val revealed: Boolean
        get() = when {
            loaded -> true
            still -> !homeDrawn.isNaN()
            else -> revealStart?.let { elapsed >= it } ?: false
        }

    /** Seconds of the home's entrance: it begins [HomeScreenTokens.ENTRANCE_AFTER] into the reveal. */
    val entranceSeconds: Float
        get() {
            val start = revealStart ?: return -HomeScreenTokens.ENTRANCE_AFTER
            return (elapsed - start) / MILLIS_PER_SECOND - HomeScreenTokens.ENTRANCE_AFTER
        }

    /**
     * Whether the home is still coming in, or has yet to: its items wait for the reveal. It has the focus from its first
     * frame all the same.
     */
    val entering: Boolean
        get() = !loaded && !still && (revealStart == null || entranceSeconds < Entrance.SECONDS)

    /** Whether the start is waiting for the home's first frame: the fish swims for as long as that takes. */
    val waiting: Boolean
        get() = !loaded && !still && homeDrawn.isNaN()

    /** Whether the clock still needs frames: something on screen moves with it. */
    val running: Boolean
        get() = showsStart && !still || entering

    /** A frame at [frameNanos]: the first one is the start's beginning. */
    fun onFrame(frameNanos: Long) {
        if (origin == NO_FRAME) origin = frameNanos
        // In double first: a float of nanoseconds is off by hundreds of them within seconds.
        elapsed = (((frameNanos - origin) / NANOS_PER_MILLI).toFloat() - holdMillis).coerceAtLeast(0f)
    }

    /** The home's first frame has been drawn, at [frameNanos]; the reveal can start once the fish has formed. */
    fun onHomeDrawn(frameNanos: Long) {
        onFrame(frameNanos)
        if (!homeDrawn.isNaN()) return
        reveal = StartTimeline.revealStart(elapsed)
        homeDrawn = elapsed
    }

    private companion object {
        const val NO_FRAME = Long.MIN_VALUE
        const val NANOS_PER_MILLI = 1_000_000.0
        const val MILLIS_PER_SECOND = 1000f
    }
}
