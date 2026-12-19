package io.github.andrianleah.lanternfish.designsystem.components

/**
 * When each part of the start's motion happens, on one clock: the milliseconds since the motion began. It begins only
 * once the home has been drawn under the start screen and the frames have gone calm; until then the start screen is
 * still, black with the launcher's name, as the window Android shows while the process starts. Nothing moves while the
 * app loads, so nothing can stutter while it does.
 *
 * The picture has its own clock, motion time in seconds ([motion]), on which `design/marea/confluenza.js` draws it.
 * As the motion begins the name fades ([name]) and the beams come in from [FIRST_MOTION]. Over [FORMATION_MILLIS] the
 * picture runs a little faster than real time, until the beams have folded into one fish ([FORMED_MOTION]), and
 * arrives at real time's speed. The home is ready by then, so the reveal starts at once and opens it over
 * [REVEAL_MILLIS] ([opening], on the picture's own scale, 0 to [OPEN]).
 */
object StartTimeline {
    /** The picture's motion time as the motion begins, in seconds: the beams' tips just in from the left. */
    const val FIRST_MOTION = 0.05f

    /** The motion time at which the beams have folded into one fish, both tails still off screen. */
    const val FORMED_MOTION = 1.54f

    /** How long the beams take to form the fish, from the motion's start; the reveal starts then. */
    const val FORMATION_MILLIS = 950f

    /** How long the reveal takes to open the home. */
    const val REVEAL_MILLIS = 650f

    /** The picture's opening when the home is fully open, on its own scale. */
    const val OPEN = 0.85f

    /** How long the name takes to fade as the beams come in: it is gone before they reach its corner. */
    const val NAME_FADE_MILLIS = 250f

    // The formation's curve: FIRST_MOTION + A q + B q² (1 − q), q the part of the formation gone; its slope at the end,
    // (A − B) / FORMATION_MILLIS, is one second a second.
    private const val MILLIS_PER_SECOND = 1000f
    private const val A = FORMED_MOTION - FIRST_MOTION
    private const val B = A - FORMATION_MILLIS / MILLIS_PER_SECOND

    /** The picture's motion time, in seconds, [elapsedMillis] into the motion. */
    fun motion(elapsedMillis: Float): Float {
        val t = elapsedMillis.coerceAtLeast(0f)
        if (t >= FORMATION_MILLIS) return FORMED_MOTION + (t - FORMATION_MILLIS) / MILLIS_PER_SECOND
        val q = t / FORMATION_MILLIS
        return FIRST_MOTION + A * q + B * q * q * (1f - q)
    }

    /** How far the reveal has opened the home at [elapsedMillis]: 0 until the fish has formed, [OPEN] at the end. */
    fun opening(elapsedMillis: Float): Float = ((elapsedMillis - FORMATION_MILLIS) / REVEAL_MILLIS).coerceIn(0f, 1f) * OPEN

    /** Whether the home has begun to show at [elapsedMillis]. */
    fun isRevealing(elapsedMillis: Float): Boolean = elapsedMillis >= FORMATION_MILLIS

    /** Whether the home is fully open at [elapsedMillis]: the start screen has nothing left to show. */
    fun isOpen(elapsedMillis: Float): Boolean = elapsedMillis >= FORMATION_MILLIS + REVEAL_MILLIS

    /** How much of the name shows at [elapsedMillis], 1 to 0. */
    fun name(elapsedMillis: Float): Float = 1f - (elapsedMillis / NAME_FADE_MILLIS).coerceIn(0f, 1f)
}
