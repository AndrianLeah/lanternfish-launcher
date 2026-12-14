package io.github.andrianleah.lanternfish.core.color

/**
 * Cross-fades the background's tint: linear per channel over [durationMs]. A new target fades
 * from the colours shown at that moment, so a retarget mid-fade never jumps. The first target
 * shows at once, since there is no colour to fade from; before it, [current] is the default tint.
 */
class ColorFade(private val durationMs: Long = 600) {
    private var from = BackgroundTint.Default
    private var to = BackgroundTint.Default
    private var startMs = 0L
    private var targeted = false

    fun target(tint: BackgroundTint, nowMs: Long) {
        if (!targeted) {
            targeted = true
            from = tint
            to = tint
        } else if (tint != to) {
            from = current(nowMs)
            to = tint
            startMs = nowMs
        }
    }

    fun current(nowMs: Long): BackgroundTint {
        val t = if (durationMs <= 0) 1f else ((nowMs - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
        if (t >= 1f) return to
        return BackgroundTint(to.c1.mixInto(from.c1, t), to.c2.mixInto(from.c2, t), to.c3.mixInto(from.c3, t))
    }
}
