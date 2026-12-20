package io.github.andrianleah.lanternfish.core.ui.fullres

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.isGone
import io.github.andrianleah.lanternfish.designsystem.DisplayScale
import io.github.andrianleah.lanternfish.designsystem.LocalDisplayScale
import kotlin.math.roundToInt

/**
 * A window's interface, drawn at the display's own resolution where the display is larger than the window.
 *
 * The Shield sends 3840 × 2160 to a 4K TV but gives every app a 1920 × 1080 window, which its display hardware then
 * enlarges: everything an app draws there is soft. This host lays the [content] out at the display's size, and keeps
 * it in the window at the window's size, where it takes the focus and receives the remote's keys; it draws it into a
 * layer on top of the window whose buffer is the display's size, pixel for pixel, and the display hardware places that
 * buffer pixel for pixel too. The content sees the display scale as [LocalDisplayScale], which the launcher's theme
 * takes into its density. Under the window lies the [underlay], for views that draw their own surface.
 *
 * Where the display is no larger than the window there is no layer, and the content draws into the window as any
 * view does. Until the layer is ready, and for good once drawing into it fails, the window draws the content too:
 * at worst a screen is as soft as it would be without the host, never empty.
 *
 * While the layer shows the content, a change in it draws the layer again, and only the layer: the window, which then
 * shows nothing of the content, is left as it is. Drawing it as well doubled the work of every frame. The layer is drawn
 * as soon as the main thread is free, right after the frame that made the change, where the window would have been
 * drawn; a change made while the layer is being drawn waits for the next frame.
 */
class FullResolutionHost internal constructor(
    context: Context,
    private val scaleSource: ScaleSource,
    private val layerDrawer: LayerDrawer,
) : FrameLayout(context) {
    constructor(context: Context) : this(context, DisplayModeScale, SurfaceLayerDrawer)

    /** Views that draw their own surface go here, under the window, so the window places them. */
    val underlay = FrameLayout(context)

    /** Where the interface is composed. */
    val content = ComposeView(context)

    /**
     * The most lines of the display the content is drawn at: 1440 draws a 4K display's interface at 2560 × 1440, which
     * the display enlarges; as many as the display has by default. A new value takes effect at once.
     */
    var renderHeight: Int = Int.MAX_VALUE
        set(value) {
            if (field == value) return
            field = value
            if (isAttachedToWindow) rescale()
        }

    private val scaleState = mutableFloatStateOf(1f)
    private var layer: SurfaceView? = null
    private var ready = false
    private var failed = false

    /** The layer's buffer, the host's size times the display scale; null when there is no layer. */
    internal var layerSize: IntSize? = null
        private set

    /**
     * Whether the window draws the content itself, as it does without a layer, before the layer is ready, until the
     * content is laid out at the layer's size, and after a failure.
     */
    internal val drawsInWindow: Boolean get() = layer == null || !ready || failed || !contentFillsLayer

    // Laid out at another size, as just after a new scale and before the layout it asks for, the content would cover
    // only part of the layer.
    private val contentFillsLayer: Boolean
        get() = layerSize.let { it != null && content.width == it.width && content.height == it.height }

    private val layerCallback = object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) = Unit
        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = onLayerReady()
        override fun surfaceDestroyed(holder: SurfaceHolder) = onLayerGone()
    }

    // Every time the window draws, the layer is drawn too: whatever changed in the content asked the window to draw.
    private val drawListener = ViewTreeObserver.OnDrawListener {
        // The window is drawn anyway: the layer is drawn with it, and needs no drawing of its own.
        cancelLayerRender()
        renderLayer()
    }

    private val mainThread = Handler(Looper.getMainLooper())
    private var layerRenderAsked = false
    private var rendering = false
    private val renderSoon = Runnable {
        layerRenderAsked = false
        renderLayer()
    }
    private val renderNextFrame = Choreographer.FrameCallback {
        layerRenderAsked = false
        renderLayer()
    }

    // The Shield may switch the TV to another mode, for instance to match a video's resolution.
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == display?.displayId) rescale()
        }
    }

    init {
        addView(underlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    /** The interface, which sees the display scale as [LocalDisplayScale] and this host's [underlay] as [LocalUnderlay]. */
    fun setContent(content: @Composable () -> Unit) {
        val underlay = Underlay { view ->
            this.underlay.addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            ({ this.underlay.removeView(view) })
        }
        this.content.setContent {
            CompositionLocalProvider(LocalDisplayScale provides scaleState.floatValue, LocalUnderlay provides underlay) {
                content()
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnDrawListener(drawListener)
        context.getSystemService(DisplayManager::class.java)?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        rescale()
    }

    override fun onDetachedFromWindow() {
        context.getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(displayListener)
        viewTreeObserver.removeOnDrawListener(drawListener)
        cancelLayerRender()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rescale()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDefaultSize(suggestedMinimumWidth, widthMeasureSpec)
        val height = getDefaultSize(suggestedMinimumHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
        // The content as large as the display: the window shows it at its own size, the layer pixel for pixel. Each
        // child is measured once: the frame's own pass measured the content at the window's size first, and so the
        // whole interface twice whenever it asked for a layout.
        val scale = scaleState.floatValue
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.isGone) continue
            val factor = if (child === content) scale else 1f
            child.measure(
                MeasureSpec.makeMeasureSpec((width * factor).roundToInt(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec((height * factor).roundToInt(), MeasureSpec.EXACTLY),
            )
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        content.layout(0, 0, content.measuredWidth, content.measuredHeight)
        // Shown in the window at the window's size: by the scale it was measured at, which is the one read last except
        // in a layout that reads a new one, before the layout that one asks for.
        val measuredScale = if (width > 0 && content.measuredWidth > 0) content.measuredWidth.toFloat() / width else 1f
        content.pivotX = 0f
        content.pivotY = 0f
        content.scaleX = 1f / measuredScale
        content.scaleY = 1f / measuredScale
        // A layer added as the host's size is first known, during this layout, was not measured with the other
        // children: left without a size, it would never get its surface.
        val current = layer ?: return
        if (current.width != width || current.height != height) {
            current.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
            current.layout(0, 0, width, height)
        }
    }

    /** Reads the display scale again, capped by [renderHeight], and adds, resizes or removes the layer to match it. */
    internal fun rescale() {
        val scale = DisplayScale.capped(scaleSource.scaleOf(this), renderHeight, resources.displayMetrics.heightPixels)
        if (scale != scaleState.floatValue) {
            scaleState.floatValue = scale
            // The content is laid out at the display's size. Posted: this may run while the host is being laid out.
            post { requestLayout() }
        }
        if (failed || scale <= 1f || width == 0 || height == 0) {
            removeLayer()
            return
        }
        val size = IntSize((width * scale).roundToInt(), (height * scale).roundToInt())
        val current = layer ?: addLayer()
        if (size != layerSize) {
            current.holder.setFixedSize(size.width, size.height)
            layerSize = size
        }
    }

    /** The layer has a surface of its size: from now on it shows the content. */
    internal fun onLayerReady() {
        if (layer == null) return
        ready = true
        invalidate()
    }

    /** The layer's surface is gone, as when another app covers the window: the window draws the content until it is back. */
    internal fun onLayerGone() {
        ready = false
        invalidate()
    }

    /** Draws the content into the layer, when there is one ready to show it and the content is laid out at its size. */
    internal fun renderLayer() {
        val current = layer ?: return
        if (drawsInWindow || width == 0) return
        rendering = true
        try {
            layerDrawer.draw(current.holder, content)
        } catch (e: Exception) {
            Log.w(TAG, "Cannot draw at the display's resolution: the window draws the interface from now on", e)
            failed = true
            // The window is drawing now, and a view tree cannot change while it is drawn.
            post { removeLayer() }
        } finally {
            rendering = false
        }
    }

    /** A change in the content: while the layer shows it, it draws the layer again, and not the window. */
    override fun onDescendantInvalidated(child: View, target: View) {
        if (child !== content || drawsInWindow) {
            super.onDescendantInvalidated(child, target)
            return
        }
        if (layerRenderAsked) return
        layerRenderAsked = true
        if (rendering) Choreographer.getInstance().postFrameCallback(renderNextFrame) else mainThread.post(renderSoon)
    }

    private fun cancelLayerRender() {
        if (!layerRenderAsked) return
        layerRenderAsked = false
        mainThread.removeCallbacks(renderSoon)
        Choreographer.getInstance().removeFrameCallback(renderNextFrame)
    }

    override fun dispatchDraw(canvas: Canvas) {
        val current = layer
        if (drawsInWindow || current == null) {
            super.dispatchDraw(canvas)
            return
        }
        // The layer shows the content: the window shows only what lies under it, through its own cleared pixels.
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        drawChild(canvas, underlay, drawingTime)
        // A layer whose view is not drawn stays black.
        drawChild(canvas, current, drawingTime)
    }

    private fun addLayer(): SurfaceView = SurfaceView(context).also {
        it.setZOrderOnTop(true)
        it.holder.setFormat(PixelFormat.TRANSLUCENT)
        it.holder.addCallback(layerCallback)
        addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        layer = it
    }

    private fun removeLayer() {
        val current = layer ?: return
        current.holder.removeCallback(layerCallback)
        removeView(current)
        layer = null
        layerSize = null
        ready = false
        invalidate()
    }

    private companion object {
        const val TAG = "LauncherFullRes"
    }
}
