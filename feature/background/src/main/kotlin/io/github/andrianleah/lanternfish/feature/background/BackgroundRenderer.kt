package io.github.andrianleah.lanternfish.feature.background

import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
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

    @Volatile private var focus: Pair<Float, Float>? = null

    @Volatile private var gain = 1f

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
    private var timedFrames = 0
    private var timedNanos = 0L

    fun setTint(t: BackgroundTint) {
        tint = t
    }

    /** The focused card's centre in shader space (see `ShaderPoint`); the glow eases toward it. */
    fun setFocus(x: Float, y: Float) {
        focus = x to y
    }

    fun setGain(g: Float) {
        gain = g
    }

    /** Starts Matrix's ripple again: call it when focus moves to another app. */
    fun restartPulse() {
        pulseStartNanos = System.nanoTime()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // A new EGL context: any earlier program went with the old one.
        program = buildProgram()
        uniforms = if (program != 0) Uniforms(program) else null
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
        GLES20.glEnableVertexAttribArray(POSITION)
        GLES20.glVertexAttribPointer(POSITION, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, QUAD.size / 2)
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
            readShader(COMMON_FILE) + "\n" + readShader(file)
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
    }

    internal companion object {
        private const val SHADER_DIR = "shaders"
        const val COMMON_FILE = "common.glsl"

        /** Two triangles as a strip, covering clip space. */
        private val QUAD = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)

        /** The fragment shader body under assets/shaders, prefixed with [COMMON_FILE]; none for Black. */
        fun shaderFile(kind: Background): String? = when (kind) {
            Background.BLACK -> null
            Background.AURORA -> "aurora.frag"
            Background.NEBULA -> "nebula.frag"
            Background.MATRIX -> "matrix.frag"
        }
    }
}
