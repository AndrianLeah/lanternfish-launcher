package io.github.andrianleah.lanternfish.core.color

object ShaderPoint {
    /** Maps a pixel to shader coordinates: origin at the centre, y up, scaled by the height. */
    fun of(x: Float, y: Float, width: Float, height: Float): Pair<Float, Float> =
        Pair((x - width / 2f) / height, (height / 2f - y) / height)
}
