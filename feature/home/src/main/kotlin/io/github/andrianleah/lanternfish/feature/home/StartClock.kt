package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.andrianleah.lanternfish.designsystem.components.StartFrame
import io.github.andrianleah.lanternfish.designsystem.components.StartTimeline

/**
 * The start's one clock. Until the home is ready the start is still, black with the name, and the clock hears of no
 * frame. From the home's first frame on it is given every frame ([onFrame]), and waits for the app to be quiet:
 * [CALM_FRAMES] frames in a row, each within [CALM_FRAME_MILLIS] of the one before, say that nothing is left to load
 * or draw for the first time (the home, the full-resolution layer, the first shaders), and after [CALM_LIMIT_MILLIS]
 * it goes on all the same. Then the motion begins, and its milliseconds ([StartTimeline]) drive the picture, the reveal
 * and the home's entrance. Its values are snapshot state read as things are drawn, so a frame of the start composes
 * nothing again.
 *
 * A frame later than [STEP_LIMIT_MILLIS] moves the clock by that much only: a slow frame slows the motion a little,
 * and never makes it jump.
 *
 * [loaded]: the home is there from the first frame, on the way back from another screen, and there is no start.
 * [still]: the device's animations are off: the name stays until the app is quiet, then leaves at once, with no motion
 * or entrance.
 */
@Stable
internal class StartClock(private val loaded: Boolean, still: Boolean) : StartFrame {
    /** The last frame's time, once there has been one. */
    private var last = NO_FRAME
    private var calmFrames = 0
    private var waited = 0f
    private var started by mutableStateOf(false)
    private var elapsed by mutableFloatStateOf(0f)

    var still by mutableStateOf(still)

    /** Whether the motion has begun: until then the start screen shows the still. */
    override val begun: Boolean
        get() = started && !still

    /** The picture's motion time, in seconds. */
    override val motion: Float
        get() = StartTimeline.motion(elapsed)

    /** How far the reveal has opened the home, on the picture's scale. */
    override val opening: Float
        get() = if (begun) StartTimeline.opening(elapsed) else 0f

    /** How much of the name shows. */
    override val name: Float
        get() = if (begun) StartTimeline.name(elapsed) else 1f

    /** Whether the start screen has anything left to show. */
    val showsStart: Boolean
        get() = when {
            loaded -> false
            !started -> true
            still -> false
            else -> !StartTimeline.isOpen(elapsed)
        }

    /** Whether the home has begun to show: the launcher is ready for use. */
    val revealed: Boolean
        get() = when {
            loaded -> true
            !started -> false
            still -> true
            else -> StartTimeline.isRevealing(elapsed)
        }

    /** Seconds of the home's entrance: it begins [HomeScreenTokens.ENTRANCE_AFTER] into the reveal. */
    val entranceSeconds: Float
        get() = (elapsed - StartTimeline.FORMATION_MILLIS) / MILLIS_PER_SECOND - HomeScreenTokens.ENTRANCE_AFTER

    /**
     * Whether the home is still coming in, or has yet to: its items wait for the reveal. It has the focus from its first
     * frame all the same.
     */
    val entering: Boolean
        get() = !loaded && !still && entranceSeconds < Entrance.SECONDS

    /** Whether the clock still needs frames: it is waiting for the app to be quiet, or something moves with it. */
    val running: Boolean
        get() = !loaded && (!started || showsStart && !still || entering)

    /** A frame at [frameNanos], from the home's first one on. */
    fun onFrame(frameNanos: Long) {
        // In double first: a float of nanoseconds is off by hundreds of them within seconds.
        val step = if (last == NO_FRAME) 0f else ((frameNanos - last) / NANOS_PER_MILLI).toFloat()
        val first = last == NO_FRAME
        last = frameNanos
        if (started) {
            elapsed += step.coerceAtMost(STEP_LIMIT_MILLIS)
            return
        }
        waited += step
        calmFrames = if (!first && step <= CALM_FRAME_MILLIS) calmFrames + 1 else 0
        if (calmFrames >= CALM_FRAMES || waited >= CALM_LIMIT_MILLIS) started = true
    }

    internal companion object {
        /** How many calm frames in a row say the app is quiet. */
        const val CALM_FRAMES = 4

        /** The longest a calm frame takes: one and a half frames at 60 Hz, so 50 Hz is calm too. */
        const val CALM_FRAME_MILLIS = 25f

        /** How long the start waits for calm frames at most, from the home's first frame. */
        const val CALM_LIMIT_MILLIS = 1000f

        /** The most a frame moves the clock: three frames at 60 Hz. */
        const val STEP_LIMIT_MILLIS = 50f

        private const val NO_FRAME = Long.MIN_VALUE
        private const val NANOS_PER_MILLI = 1_000_000.0
        private const val MILLIS_PER_SECOND = 1000f
    }
}
