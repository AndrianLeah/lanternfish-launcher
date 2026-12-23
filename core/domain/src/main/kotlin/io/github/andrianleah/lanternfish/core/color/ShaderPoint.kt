package io.github.andrianleah.lanternfish.core.color

/** A point in shader coordinates: origin at the centre, y up, scaled by the height. */
data class ShaderPoint(val x: Float, val y: Float) {
    companion object {
        /** The pixel [x], [y] of a screen [width] by [height]. */
        fun of(x: Float, y: Float, width: Float, height: Float) =
            ShaderPoint((x - width / 2f) / height, (height / 2f - y) / height)
    }
}
