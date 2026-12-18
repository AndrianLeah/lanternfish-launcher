package io.github.andrianleah.lanternfish.designsystem.components

/**
 * When each part of the start happens, on one clock: the milliseconds since the start screen's first frame.
 *
 * The picture has its own clock, motion time in seconds ([motion]), on which `design/marea/confluenza.js` draws it.
 * The first frame is already at [FIRST_MOTION], so the beams are on screen at once. Over [FORMATION_MILLIS] the
 * picture runs a little faster than real time, until the beams have folded into the fish ([FORMED_MOTION]), and
 * arrives at real time's speed, at which it runs on: the fish swims while the home loads.
 *
 * The reveal starts when both the formation is over and the home has drawn its first frame ([revealStart]), and opens
 * the home over [REVEAL_MILLIS] ([opening], on the picture's own scale, 0 to [OPEN]). Whether and when the home is
 * ready changes only when the reveal starts: never the picture before it.
 */
object StartTimeline {
    /** The picture's motion time on the first frame, in seconds: the beams have just come in. */
    const val FIRST_MOTION = 0.23f

    /** The motion time at which the beams have folded into one fish, both tails still off screen. */
    const val FORMED_MOTION = 1.54f

    /** The fish settled in its swim: the pose drawn, still, when the system's animations are off. */
    const val SETTLED_MOTION = 2.2f

    /** How long the beams take to form the fish, from the first frame: the shortest the start can wait. */
    const val FORMATION_MILLIS = 850f

    /** How long the reveal takes to open the home, once it starts. */
    const val REVEAL_MILLIS = 650f

    /** The picture's opening when the home is fully open, on its own scale. */
    const val OPEN = 0.85f

    /**
     * How long the first frame stands, on Android 11 and older, before the clock starts: the starting window, which
     * shows the same frame, fades out over the app's first frames for 160 ms, and the beams would show twice if they
     * moved under it. From Android 12 the system's splash shows the icon instead, and the beams move at once.
     */
    const val STARTING_WINDOW_MILLIS = 200f

    // The formation's curve: FIRST_MOTION + A q + B q² (1 − q), q the part of the formation gone; its slope at the end,
    // (A − B) / FORMATION_MILLIS, is one second a second.
    private const val A = FORMED_MOTION - FIRST_MOTION
    private const val B = 0.46f

    /** The picture's motion time, in seconds, [elapsedMillis] after the start screen's first frame. */
    fun motion(elapsedMillis: Float): Float {
        val t = elapsedMillis.coerceAtLeast(0f)
        if (t >= FORMATION_MILLIS) return FORMED_MOTION + (t - FORMATION_MILLIS) / MILLIS_PER_SECOND
        val q = t / FORMATION_MILLIS
        return FIRST_MOTION + A * q + B * q * q * (1f - q)
    }

    /** When the reveal starts, for a home first drawn at [homeDrawnMillis]: never before the fish has formed. */
    fun revealStart(homeDrawnMillis: Float?): Float? = homeDrawnMillis?.coerceAtLeast(FORMATION_MILLIS)

    /** How far the reveal has opened the home at [elapsedMillis], 0 until [revealStartMillis] and [OPEN] at its end. */
    fun opening(elapsedMillis: Float, revealStartMillis: Float?): Float {
        if (revealStartMillis == null) return 0f
        return ((elapsedMillis - revealStartMillis) / REVEAL_MILLIS).coerceIn(0f, 1f) * OPEN
    }

    /** Whether the home is fully open at [elapsedMillis]: the start screen has nothing left to show. */
    fun isOpen(elapsedMillis: Float, revealStartMillis: Float?): Boolean =
        revealStartMillis != null && elapsedMillis >= revealStartMillis + REVEAL_MILLIS

    private const val MILLIS_PER_SECOND = 1000f
}
