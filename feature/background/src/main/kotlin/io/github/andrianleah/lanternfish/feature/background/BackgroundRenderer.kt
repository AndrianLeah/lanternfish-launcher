package io.github.andrianleah.lanternfish.feature.background

import kotlin.math.roundToInt
import io.github.andrianleah.lanternfish.designsystem.components.ShapeTable
import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
import io.github.andrianleah.lanternfish.core.color.ShaderPoint
import io.github.andrianleah.lanternfish.core.color.ColorFade
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Locale
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.exp
import kotlin.math.min

internal const val BACKGROUND_LOG_TAG = "LauncherBg"

/** The prototype's vertex shader: the quad's corners are already in clip space. */
private const val VERTEX_SHADER = "attribute vec2 a; void main(){ gl_Position = vec4(a, 0.0, 1.0); }"
private const val POSITION = 0

/** Added to the animation time, as in the prototype, so the first frame is not the shaders' start. */
private const val TIME_OFFSET_S = 40.0

/** The longest step the animation takes between two frames, so a pause never makes it jump. */
private const val MAX_STEP_S = 0.1f

/** The ripple has faded long before this; a pulse that never happened starts here. */
private const val MAX_PULSE_S = 100f

/** How fast the glow follows the focused card, as in the prototype: about 0.6 s to settle. */
private const val FOCUS_EASE_RATE = 5f

/** Below the screen, so there is no glow before any card has had focus. */
private const val NO_FOCUS_Y = -2f

private const val LOG_EVERY_FRAMES = 120

/** How long a shape takes to turn into another, over the whole screen; a new app waits for it, so no shape ever jumps. */
private const val SHAPE_CHANGE_S = 1.2f

/** The shape before any app has had focus: a round one, with twelve soft lobes. */
private const val FIRST_SHAPE = 4

/**
 * Draws one background shader on a full-screen quad. GL runs only on the GL thread: the shaders
 * compile there, and a shader that fails to compile or link is logged and leaves the frame black.
 * The setters may be called from the main thread; they only store values the next frame reads.
 * With [logFrameTimes] every frame waits for the GPU (glFinish) and the average time of draw plus
 * glFinish is logged every 120 frames.
 */
class BackgroundRenderer(
    private val assets: AssetManager,
    private val kind: Background,
    private val logFrameTimes: Boolean = false,
) : GLSurfaceView.Renderer {
    // Written on the main thread, read on the GL thread.
    @Volatile private var tint = BackgroundTint.Default

    @Volatile private var focus: ShaderPoint? = null

    @Volatile private var gain = 1f

    @Volatile private var wantedShape = FIRST_SHAPE

    /** Whether a shape is turning into another, which needs every frame. */
    @Volatile var changing = false
        private set

    @Volatile private var pulseStartNanos = System.nanoTime() - (MAX_PULSE_S * 1e9f).toLong()

    // GL thread only.
    private val fade = ColorFade(LauncherMotion.BACKGROUND_FADE_MS.toLong())
    private val quad: FloatBuffer = ByteBuffer.allocateDirect(QUAD.size * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(QUAD).position(0) }
    private var program = 0
    private var uniforms: Uniforms? = null
    private var width = 1
    private var height = 1
    private var animationSeconds = 0.0
    private var lastFrameNanos = 0L
    private var focusX = 0f
    private var focusY = NO_FOCUS_Y
    private var focusPlaced = false
    private var shapes = 0
    private var shape = FIRST_SHAPE
    private var lastShape = FIRST_SHAPE
    private var shapeSeconds = MAX_PULSE_S
    private var shapeChanges = 0
    private var timedFrames = 0
    private var timedNanos = 0L

    fun setTint(t: BackgroundTint) {
        tint = t
    }

    /** The focused card's centre; the glow eases toward it. */
    fun setFocus(point: ShaderPoint) {
        focus = point
    }

    fun setGain(g: Float) {
        gain = g
    }

    /** The app's shape, by its index in [ShapeTable]: what is on screen turns into it. */
    fun setShape(index: Int) {
        wantedShape = index
    }

    /** Starts Matrix's ripple again: call it when focus moves to another app. */
    fun restartPulse() {
        pulseStartNanos = System.nanoTime()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // A new EGL context: any earlier program went with the old one.
        program = buildProgram()
        uniforms = if (program != 0) Uniforms(program) else null
        shapes = if (program != 0 && kind.hasShapes) shapeTexture() else 0
        GLES20.glClearColor(0f, 0f, 0f, 1f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width
        this.height = height
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        // Animation time advances only while frames are drawn, so it does not jump after a pause.
        val step = if (lastFrameNanos == 0L) 0f else min((now - lastFrameNanos) / 1e9f, MAX_STEP_S)
        lastFrameNanos = now
        animationSeconds += step
        draw(now, step)
        if (logFrameTimes) {
            GLES20.glFinish()
            logFrameTime(System.nanoTime() - now)
        }
    }

    private fun draw(nowNanos: Long, step: Float) {
        val u = uniforms
        if (u == null) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            return
        }
        GLES20.glUseProgram(program)
        GLES20.glUniform2f(u.res, width.toFloat(), height.toFloat())
        GLES20.glUniform1f(u.time, (animationSeconds + TIME_OFFSET_S).toFloat())
        val nowMs = nowNanos / 1_000_000
        fade.target(tint, nowMs)
        val colours = fade.current(nowMs)
        colour(u.c1, colours.c1)
        colour(u.c2, colours.c2)
        colour(u.c3, colours.c3)
        moveFocus(step)
        GLES20.glUniform2f(u.focus, focusX, focusY)
        GLES20.glUniform1f(u.pulse, ((nowNanos - pulseStartNanos) / 1e9f).coerceIn(0f, MAX_PULSE_S))
        GLES20.glUniform1f(u.gain, gain)
        if (shapes != 0) drawShapes(u, step)
        GLES20.glEnableVertexAttribArray(POSITION)
        GLES20.glVertexAttribPointer(POSITION, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, QUAD.size / 2)
    }

    /** The last shape, this one, and how long ago it changed; the newest app's comes once the change before is over. */
    private fun drawShapes(u: Uniforms, step: Float) {
        shapeSeconds = min(shapeSeconds + step, MAX_PULSE_S)
        val wanted = wantedShape
        if (wanted != shape && shapeSeconds >= SHAPE_CHANGE_S) {
            lastShape = shape
            shape = wanted
            shapeSeconds = 0f
            shapeChanges++
        }
        changing = shapeSeconds < SHAPE_CHANGE_S
        GLES20.glUniform1f(u.from, lastShape.toFloat())
        GLES20.glUniform1f(u.to, shape.toFloat())
        GLES20.glUniform1f(u.since, shapeSeconds)
        GLES20.glUniform1f(u.count, shapeChanges.toFloat())
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shapes)
        GLES20.glUniform1i(u.shapes, 0)
    }

    /**
     * [ShapeTable] as a texture, a row per shape: each distance in two bytes, then the next direction's, so that one
     * read is enough to blend between them. Eight bits would show as steps along an edge as large as the screen.
     */
    private fun shapeTexture(): Int {
        val radii = ShapeTable.radii
        val bytes = ByteBuffer.allocateDirect(ShapeTable.ANGLES * SHAPE_ROWS * 4)
        for (row in 0 until SHAPE_ROWS) for (i in 0 until ShapeTable.ANGLES) {
            fun at(angle: Int) = if (row < ShapeTable.count) {
                (radii[row * ShapeTable.ANGLES + angle % ShapeTable.ANGLES] * 65535f).roundToInt()
            } else {
                0
            }
            for (v in intArrayOf(at(i), at(i + 1))) {
                bytes.put((v shr 8).toByte())
                bytes.put((v and 0xFF).toByte())
            }
        }
        bytes.position(0)
        val id = IntArray(1)
        GLES20.glGenTextures(1, id, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
        for (filter in intArrayOf(GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_TEXTURE_MAG_FILTER)) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, filter, GLES20.GL_NEAREST)
        }
        for (wrap in intArrayOf(GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_TEXTURE_WRAP_T)) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, wrap, GLES20.GL_CLAMP_TO_EDGE)
        }
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, ShapeTable.ANGLES, SHAPE_ROWS, 0,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, bytes,
        )
        return id[0]
    }

    /** The first point is taken at once; later ones are eased toward, as in the prototype. */
    private fun moveFocus(step: Float) {
        val (x, y) = focus ?: return
        if (!focusPlaced) {
            focusX = x
            focusY = y
            focusPlaced = true
            return
        }
        val k = 1f - exp(-step * FOCUS_EASE_RATE)
        focusX += (x - focusX) * k
        focusY += (y - focusY) * k
    }

    private fun colour(location: Int, c: Argb) {
        GLES20.glUniform3f(location, c.red / 255f, c.green / 255f, c.blue / 255f)
    }

    private fun buildProgram(): Int {
        val file = shaderFile(kind) ?: return 0
        val source = try {
            listOfNotNull(COMMON_FILE, SHAPES_FILE.takeIf { kind.hasShapes }, file).joinToString("\n") { readShader(it) }
        } catch (e: IOException) {
            Log.e(BACKGROUND_LOG_TAG, "Cannot read $file", e)
            return 0
        }
        val vertex = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER, "vertex shader")
        val fragment = compile(GLES20.GL_FRAGMENT_SHADER, source, file)
        if (vertex == 0 || fragment == 0) {
            GLES20.glDeleteShader(vertex)
            GLES20.glDeleteShader(fragment)
            return 0
        }
        val linked = GLES20.glCreateProgram()
        GLES20.glAttachShader(linked, vertex)
        GLES20.glAttachShader(linked, fragment)
        GLES20.glBindAttribLocation(linked, POSITION, "a")
        GLES20.glLinkProgram(linked)
        // Flagged for deletion: they go when the program does.
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
        val status = IntArray(1)
        GLES20.glGetProgramiv(linked, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(BACKGROUND_LOG_TAG, "$file did not link: ${GLES20.glGetProgramInfoLog(linked)}")
            GLES20.glDeleteProgram(linked)
            return 0
        }
        return linked
    }

    private fun compile(type: Int, source: String, name: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(BACKGROUND_LOG_TAG, "$name did not compile: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun readShader(name: String): String =
        assets.open("$SHADER_DIR/$name").bufferedReader().use { it.readText() }

    private fun logFrameTime(nanos: Long) {
        timedNanos += nanos
        if (++timedFrames < LOG_EVERY_FRAMES) return
        val ms = timedNanos / 1e6 / timedFrames
        val line = String.format(Locale.ROOT, "%s: %.2f ms a frame (draw + glFinish, %d frames)", kind, ms, timedFrames)
        Log.d(BACKGROUND_LOG_TAG, line)
        timedFrames = 0
        timedNanos = 0L
    }

    private class Uniforms(program: Int) {
        val res = GLES20.glGetUniformLocation(program, "uRes")
        val time = GLES20.glGetUniformLocation(program, "uTime")
        val c1 = GLES20.glGetUniformLocation(program, "uC1")
        val c2 = GLES20.glGetUniformLocation(program, "uC2")
        val c3 = GLES20.glGetUniformLocation(program, "uC3")
        val focus = GLES20.glGetUniformLocation(program, "uFocus")
        val pulse = GLES20.glGetUniformLocation(program, "uPulse")
        val gain = GLES20.glGetUniformLocation(program, "uGain")
        val shapes = GLES20.glGetUniformLocation(program, "uShapes")
        val from = GLES20.glGetUniformLocation(program, "uFrom")
        val to = GLES20.glGetUniformLocation(program, "uTo")
        val since = GLES20.glGetUniformLocation(program, "uSince")
        val count = GLES20.glGetUniformLocation(program, "uCount")
    }

    internal companion object {
        private const val SHADER_DIR = "shaders"
        const val COMMON_FILE = "common.glsl"
        const val SHAPES_FILE = "shapes.glsl"

        /** The texture's height: a power of two that holds every shape. */
        private const val SHAPE_ROWS = 16

        /** Two triangles as a strip, covering clip space. */
        private val QUAD = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)

        /** The fragment shader body under assets/shaders, after [COMMON_FILE] and, for the shapes, [SHAPES_FILE]. */
        fun shaderFile(kind: Background): String? = when (kind) {
            Background.BLACK, Background.PHOTO -> null
            Background.MOSAIC -> "mosaic.frag"
            Background.BADGES -> "badges.frag"
            Background.RINGS -> "rings.frag"
            Background.SHAPE -> "shape.frag"
            Background.AURORA -> "aurora.frag"
            Background.NEBULA -> "nebula.frag"
            Background.MATRIX -> "matrix.frag"
        }
    }
}
