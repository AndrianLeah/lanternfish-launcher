package io.github.andrianleah.lanternfish.feature.background

import io.github.andrianleah.lanternfish.designsystem.components.ShapeTable
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.opengl.GLSurfaceView
import android.view.Choreographer
import androidx.compose.ui.unit.IntSize
import io.github.andrianleah.lanternfish.core.settings.Background

/**
 * The GL surface of one background, its buffer as large as [BackgroundSize] says for its kind at the display [scale]:
 * the scenes small and stretched to the screen, the shapes with their crisp edges as large as the display shows them.
 * It starts paused and hidden; while running it draws a frame on
 * every second vsync (30 fps), and on every one while a shape turns into another. Its surface
 * lies under the window, so it shows only where the views above it are transparent.
 */
@SuppressLint("ViewConstructor")
class BackgroundView(context: Context, kind: Background, scale: Float = 1f) : GLSurfaceView(context) {
    val renderer = BackgroundRenderer(
        context.assets,
        kind,
        logFrameTimes = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
    )
    private val choreographer = Choreographer.getInstance()
    private var running = false
    private var focusKey: Any? = null

    private val everyOtherVsync = object : Choreographer.FrameCallback {
        private var skip = false

        override fun doFrame(frameTimeNanos: Long) {
            if (!skip || renderer.changing) requestRender()
            skip = !skip
            choreographer.postFrameCallback(this)
        }
    }

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 0, 0, 0)
        // The window's pixels, the same metrics the display scale is measured against: times the scale, the display's.
        val window = context.resources.displayMetrics.let { IntSize(it.widthPixels, it.heightPixels) }
        val size = BackgroundSize.of(kind, scale, window)
        holder.setFixedSize(size.width, size.height)
        // Back on the home, the shaders need no new compile.
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        onPause()
        visibility = INVISIBLE
    }

    /** Running: visible and drawing. Not running: paused, frame callback removed, and hidden. */
    fun setRunning(running: Boolean) {
        if (running == this.running) return
        this.running = running
        if (running) {
            visibility = VISIBLE
            onResume()
            startFrames()
        } else {
            choreographer.removeFrameCallback(everyOtherVsync)
            onPause()
            visibility = INVISIBLE
        }
    }

    /** What has focus: the app's package. A change to another non-null key restarts the ripple and changes the shape. */
    fun setFocusKey(key: Any?) {
        if (key == focusKey) return
        focusKey = key
        if (key == null) return
        renderer.restartPulse()
        renderer.setShape(ShapeTable.indexFor(key.toString()))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // A re-attached GLSurfaceView starts a new GL thread, which is not paused.
        if (running) startFrames() else onPause()
    }

    override fun onDetachedFromWindow() {
        choreographer.removeFrameCallback(everyOtherVsync)
        super.onDetachedFromWindow()
    }

    private fun startFrames() {
        if (!isAttachedToWindow) return
        choreographer.removeFrameCallback(everyOtherVsync)
        choreographer.postFrameCallback(everyOtherVsync)
    }
}
