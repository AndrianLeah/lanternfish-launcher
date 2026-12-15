package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Shader
import android.graphics.Paint
import android.graphics.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * How many points an outline is made of. A large shape is drawn with all of them, or its round lobes would show straight
 * sides; on a small one every other is enough.
 */
private const val POINTS = 256
private const val LARGE = 160f
private const val TURN = (2.0 * PI).toFloat()
private val Cos = FloatArray(POINTS) { cos(it * TURN / POINTS) }
private val Sin = FloatArray(POINTS) { sin(it * TURN / POINTS) }

/**
 * One of the app icons' Material shapes, which can change into another: its outline is how far its edge is from its
 * centre in each direction, as [ShapeTable] has them.
 */
@Stable
class LiveShape(index: Int) {
    private var from by mutableStateOf(outline(index))
    private var to by mutableStateOf(from)
    private val progress = Animatable(1f)

    /** The shape it is, or is becoming. */
    var index by mutableIntStateOf(index)
        private set

    /** Becomes the shape [next], from however it looks now. */
    suspend fun become(next: Int) {
        if (next == index) return
        from = now()
        to = outline(next)
        index = next
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 120f))
    }

    private fun now(): FloatArray {
        val t = progress.value
        return FloatArray(POINTS) { from[it] + (to[it] - from[it]) * t }
    }

    private val mesh = ShapeMesh(POINTS)
    private val colors = IntArray(mesh.opacity.size)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    /** Draws it [radius] large around [centre], [turned] by an angle in radians. */
    fun DrawScope.drawShape(centre: Offset, radius: Float, turned: Float, color: Color) {
        if (radius < 1f) return
        mesh.fill(place(centre, radius, turned), centre.x, centre.y, pixel = 1f)
        drawMesh(color, null)
    }

    /** Draws it filled with what [fill] paints, such as a photo. */
    fun DrawScope.drawShape(centre: Offset, radius: Float, turned: Float, fill: Shader, alpha: Float = 1f) {
        if (radius < 1f) return
        mesh.fill(place(centre, radius, turned), centre.x, centre.y, pixel = 1f)
        drawMesh(Color.White.copy(alpha = alpha.coerceIn(0f, 1f)), fill)
    }

    /** Draws its outline with a line [width] wide and round at its ends, [part] of the way around. */
    fun DrawScope.drawOutline(centre: Offset, radius: Float, turned: Float, color: Color, width: Float, part: Float = 1f) {
        if (radius < 1f || part <= 0f) return
        val count = place(centre, radius, turned)
        mesh.line(count, if (part >= 1f) Float.MAX_VALUE else mesh.length(count) * part, width, pixel = 1f)
        drawMesh(color, null)
        if (part < 1f) {
            drawCircle(color, width / 2, Offset(mesh.points[0], mesh.points[1]))
            drawCircle(color, width / 2, Offset(mesh.endX, mesh.endY))
        }
    }

    private fun DrawScope.drawMesh(color: Color, fill: Shader?) {
        val argb = color.toArgb()
        val alpha = argb ushr 24
        for (i in 0 until mesh.vertexCount) colors[i] = (argb and 0xFFFFFF) or ((alpha * mesh.opacity[i] + 0.5f).toInt() shl 24)
        paint.shader = fill
        drawContext.canvas.nativeCanvas.drawVertices(
            Canvas.VertexMode.TRIANGLES,
            mesh.vertexCount * 2,
            mesh.vertices,
            0,
            // The fill is where the shape is drawn: each point takes the colour it has there.
            if (fill == null) null else mesh.vertices,
            0,
            colors,
            0,
            mesh.indices,
            0,
            mesh.indexCount,
            paint,
        )
    }

    /** Puts the outline into the mesh's points, and says how many they are. */
    private fun place(centre: Offset, radius: Float, turned: Float): Int {
        val step = if (radius > LARGE) 1 else 2
        val t = progress.value
        val c = cos(turned) * radius
        val s = sin(turned) * radius
        val from = from
        val to = to
        var at = 0
        for (i in 0 until POINTS step step) {
            val r = from[i] + (to[i] - from[i]) * t
            mesh.points[at++] = centre.x + r * (Cos[i] * c - Sin[i] * s)
            mesh.points[at++] = centre.y + r * (Cos[i] * s + Sin[i] * c)
        }
        return at / 2
    }

    /**
     * The outline as a path, for a picture that is drawn once and stays: one that moves is drawn as above (see
     * [ShapeMesh]).
     */
    internal fun outline(path: Path, centre: Offset, radius: Float): Path {
        val count = place(centre, radius, 0f)
        path.rewind()
        path.moveTo(mesh.points[0], mesh.points[1])
        for (i in 1 until count) path.lineTo(mesh.points[2 * i], mesh.points[2 * i + 1])
        path.close()
        return path
    }

    private companion object {
        fun outline(index: Int) = FloatArray(POINTS) { ShapeTable.radii[index * ShapeTable.ANGLES + it * (ShapeTable.ANGLES / POINTS)] }
    }
}

/** The shape of the app [key], which never changes. */
@Composable
internal fun rememberAppShape(key: String): LiveShape = remember(key) { LiveShape(ShapeTable.indexFor(key)) }

/**
 * An angle in radians that grows by [speed] each second while [running], for a shape that turns slowly: it is read as
 * things are drawn, so nothing is composed again. It stands still when the device's animations are off.
 */
@Composable
fun rememberSlowTurn(running: Boolean, speed: Float): () -> Float {
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running, speed) {
        if (!running || coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                // A frame that comes late must not make it jump.
                angle.floatValue = (angle.floatValue + speed * ((now - last) / 1e9f).coerceAtMost(0.05f)) % TURN
                last = now
            }
        }
    }
    return remember { { angle.floatValue } }
}
