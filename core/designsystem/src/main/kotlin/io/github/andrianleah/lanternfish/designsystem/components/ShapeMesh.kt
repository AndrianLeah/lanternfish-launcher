package io.github.andrianleah.lanternfish.designsystem.components

import kotlin.math.hypot

/**
 * An outline as triangles, which the graphics chip takes as they are. A path that changes every frame is something else:
 * Android paints each one into a picture of its own and keeps the pictures, and a turning shape as tall as the screen
 * filled 370 MB of the Shield's 2 GB, until the launcher itself was closed. The edge is softened over one pixel, by
 * triangles that fade out.
 *
 * The points go around the centre once, each farther on than the one before, so that a fan from the centre fills them.
 */
internal class ShapeMesh(private val most: Int) {
    /** The outline, x and y of each point in turn. */
    val points = FloatArray(most * 2)

    /** What [fill] and [line] make: x and y of each vertex, how opaque each is, and the triangles between them. */
    val vertices = FloatArray((most + 1) * 4 * 2)
    val opacity = FloatArray((most + 1) * 4)
    var indices = ShortArray(0)
        private set
    var vertexCount = 0
        private set
    var indexCount = 0
        private set

    private val fills = HashMap<Int, ShortArray>()
    private val bands by lazy { bandIndices(most) }

    /** Fills the first [count] points, around [x] and [y], with an edge [pixel] wide. */
    fun fill(count: Int, x: Float, y: Float, pixel: Float) {
        vertexCount = 0
        add(x, y, 0f, 0f, 0f, 1f)
        for (i in 0 until count) {
            normal(i, count)
            add(points[2 * i], points[2 * i + 1], nx, ny, -pixel / 2, 1f)
            add(points[2 * i], points[2 * i + 1], nx, ny, pixel / 2, 0f)
        }
        indices = fills.getOrPut(count) { fillIndices(count) }
        indexCount = indices.size
    }

    /** How long the outline of the first [count] points is, all the way around. */
    fun length(count: Int): Float {
        var length = 0f
        for (i in 0 until count) length += side(i, count)
        return length
    }

    /**
     * A line [width] wide along the first [count] points, from the first one and [long] at most, with edges [pixel] wide.
     * Where it ends is in [endX] and [endY].
     */
    fun line(count: Int, long: Float, width: Float, pixel: Float) {
        vertexCount = 0
        var left = long
        var sides = 0
        normal(0, count)
        across(points[0], points[1], nx, ny, width, pixel)
        endX = points[0]
        endY = points[1]
        while (sides < count && left > 0f) {
            val next = (sides + 1) % count
            val side = side(sides, count)
            val part = if (side > 0f) (left / side).coerceAtMost(1f) else 1f
            normal(sides, count)
            val fromX = nx
            val fromY = ny
            normal(next, count)
            endX = points[2 * sides] + (points[2 * next] - points[2 * sides]) * part
            endY = points[2 * sides + 1] + (points[2 * next + 1] - points[2 * sides + 1]) * part
            across(endX, endY, fromX + (nx - fromX) * part, fromY + (ny - fromY) * part, width, pixel)
            left -= side
            sides++
        }
        indices = bands
        indexCount = sides * BAND
    }

    var endX = 0f
        private set
    var endY = 0f
        private set

    private var nx = 0f
    private var ny = 0f

    /** Which way is out at point [i]: square to the line between the points beside it. */
    private fun normal(i: Int, count: Int) {
        val before = (i + count - 1) % count
        val after = (i + 1) % count
        val tx = points[2 * after] - points[2 * before]
        val ty = points[2 * after + 1] - points[2 * before + 1]
        val length = hypot(tx, ty).coerceAtLeast(1e-6f)
        nx = ty / length
        ny = -tx / length
    }

    private fun side(i: Int, count: Int): Float {
        val next = (i + 1) % count
        return hypot(points[2 * next] - points[2 * i], points[2 * next + 1] - points[2 * i + 1])
    }

    /** The four vertices of a line at one of its points, from its outer edge to the inner one. */
    private fun across(x: Float, y: Float, nx: Float, ny: Float, width: Float, pixel: Float) {
        add(x, y, nx, ny, (width + pixel) / 2, 0f)
        add(x, y, nx, ny, (width - pixel) / 2, 1f)
        add(x, y, nx, ny, -(width - pixel) / 2, 1f)
        add(x, y, nx, ny, -(width + pixel) / 2, 0f)
    }

    private fun add(x: Float, y: Float, nx: Float, ny: Float, out: Float, opaque: Float) {
        vertices[2 * vertexCount] = x + nx * out
        vertices[2 * vertexCount + 1] = y + ny * out
        opacity[vertexCount++] = opaque
    }

    private companion object {
        /** How many indices a side of a line takes: three strips of two triangles. */
        const val BAND = 18

        fun fillIndices(count: Int): ShortArray {
            val into = ShortArray(count * 9)
            var at = 0
            for (i in 0 until count) {
                val here = 1 + 2 * i
                val next = 1 + 2 * ((i + 1) % count)
                for (v in intArrayOf(0, here, next, here, here + 1, next + 1, here, next + 1, next)) into[at++] = v.toShort()
            }
            return into
        }

        fun bandIndices(count: Int): ShortArray {
            val into = ShortArray(count * BAND)
            var at = 0
            for (i in 0 until count) {
                for (strip in 0 until 3) {
                    val a = 4 * i + strip
                    for (v in intArrayOf(a, a + 1, a + 5, a, a + 5, a + 4)) into[at++] = v.toShort()
                }
            }
            return into
        }
    }
}
