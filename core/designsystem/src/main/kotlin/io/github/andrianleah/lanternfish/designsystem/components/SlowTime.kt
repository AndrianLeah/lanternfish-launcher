package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import kotlin.math.PI

/**
 * Time for slow motion, read as things are drawn so that nothing is composed again: the seconds that passed while it
 * ran. Given every frame, it moves on every [frames]th only, by the time those frames took, so what follows it keeps its
 * speed; a frame that comes late counts for [AppShapeTokens.SLOW_STEP_LIMIT] seconds at most, so nothing jumps.
 * Everything read from one of these moves on the same frames and costs one drawing, where two of them could move on
 * alternate frames and draw on every one.
 */
@Stable
class SlowTime internal constructor(private val frames: Int) {
    private val seconds = mutableDoubleStateOf(0.0)
    private var last = NO_FRAME
    private var count = 0
    private var pending = 0f

    /** The seconds so far. */
    val now: Double get() = seconds.doubleValue

    /** An angle in radians that grows by [speed] each second, within a full turn. */
    fun turn(speed: Float): Float = (now * speed % TURN).toFloat()

    /** How far a stretch of [length] seconds begun at [start], a reading of [now], has gone: from 0 to 1. */
    fun since(start: Double, length: Float): Float = ((now - start) / length).coerceIn(0.0, 1.0).toFloat()

    /** A frame at [nanos]; true when the time moved. */
    internal fun onFrame(nanos: Long): Boolean {
        if (last == NO_FRAME) {
            last = nanos
            return false
        }
        pending += ((nanos - last) / NANOS_PER_SECOND).coerceAtMost(AppShapeTokens.SLOW_STEP_LIMIT)
        last = nanos
        if (++count < frames) return false
        count = 0
        seconds.doubleValue += pending
        pending = 0f
        return true
    }

    /** It goes on from where it stopped: the time it stood still does not count. */
    internal fun resume() {
        last = NO_FRAME
        count = 0
        pending = 0f
    }

    private companion object {
        const val NO_FRAME = Long.MIN_VALUE
        const val NANOS_PER_SECOND = 1e9f
        const val TURN = 2 * PI
    }
}

/**
 * A [SlowTime] that runs while [running] and moves on every [AppShapeTokens.SLOW_TURN_FRAMES]th frame, which halves
 * what slow motion draws. It stands still when the device's animations are off.
 */
@Composable
fun rememberSlowTime(running: Boolean): SlowTime {
    val time = remember { SlowTime(AppShapeTokens.SLOW_TURN_FRAMES) }
    LaunchedEffect(time, running) {
        if (!running || coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        time.resume()
        val frame: (Long) -> Unit = { now -> time.onFrame(now) }
        while (true) withInfiniteAnimationFrameNanos(frame)
    }
    return time
}
