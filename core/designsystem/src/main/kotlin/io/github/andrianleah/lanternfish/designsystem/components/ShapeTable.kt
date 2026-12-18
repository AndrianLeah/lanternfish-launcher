package io.github.andrianleah.lanternfish.designsystem.components

import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * The Material shapes of the app icons as numbers, for a shader to draw: how far each one's edge is from its centre, in
 * [ANGLES] directions. Every shape is one line seen from its centre, so a distance per direction says it all, and one
 * shape turns into another by blending the distances.
 */
object ShapeTable {
    const val ANGLES = 512

    /** How many shapes there are: an app's is one of them, see [indexFor]. */
    val count: Int get() = IconShapes.focus.size

    /** The shape of the app [key]'s icon. */
    fun indexFor(key: String): Int = IconShapes.indexFor(key)

    /** The distances, shape after shape, each from 0 to 1, its farthest point. Made once: it walks every outline. */
    val radii: FloatArray by lazy {
        FloatArray(count * ANGLES).also { all ->
            IconShapes.focus.forEachIndexed { i, shape -> outline(shape).copyInto(all, i * ANGLES) }
        }
    }

    /** One shape's distances alone, as [radii] holds them, without walking the others. */
    fun outline(shape: RoundedPolygon): FloatArray {
        // The outline as points around the centre of the unit square, in order of direction.
        val points = shape.cubics.flatMap { c ->
            (0 until STEPS).map { s ->
                val t = s / STEPS.toFloat()
                val u = 1f - t
                fun at(a: Float, b: Float, d: Float, e: Float) = u * u * u * a + 3f * u * u * t * b + 3f * u * t * t * d + t * t * t * e
                val x = at(c.anchor0X, c.control0X, c.control1X, c.anchor1X) - 0.5f
                val y = at(c.anchor0Y, c.control0Y, c.control1Y, c.anchor1Y) - 0.5f
                val angle = atan2(y, x).let { if (it < 0f) it + TURN else it }
                angle to hypot(x, y)
            }
        }.sortedBy { it.first }
        val farthest = points.maxOf { it.second }
        var next = 0
        return FloatArray(ANGLES) { i ->
            val angle = i * TURN / ANGLES
            while (next < points.size && points[next].first < angle) next++
            // Across the start of the turn, the neighbours are the last point and the first.
            val (a0, r0) = if (next == 0) points.last().let { it.first - TURN to it.second } else points[next - 1]
            val (a1, r1) = if (next == points.size) points.first().let { it.first + TURN to it.second } else points[next]
            val t = if (a1 > a0) (angle - a0) / (a1 - a0) else 0f
            (r0 + (r1 - r0) * t) / farthest
        }
    }

    private const val STEPS = 24
    private const val TURN = (2.0 * PI).toFloat()
}
