package io.github.andrianleah.lanternfish.core.ui.fullres

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.hardware.display.DisplayManager
import android.os.Looper
import android.view.Display
import android.view.SurfaceView
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.designsystem.LocalDisplayScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowDisplayManager
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.time.Duration

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class FullResolutionHostTest {
    /** The width of the content each time the layer was drawn. */
    private val drawn = ArrayList<Int>()
    private val recording = LayerDrawer { _, content -> drawn += content.width }

    private fun laidOut(scale: Float, drawer: LayerDrawer = recording) = laidOut(ScaleSource { scale }, drawer)

    /** A host filling an activity, laid out at the 1920 × 1080 window of a TV. */
    private fun laidOut(source: ScaleSource, drawer: LayerDrawer = recording): FullResolutionHost {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val host = FullResolutionHost(activity, source, drawer)
        activity.setContentView(host)
        host.measure(exactly(1920), exactly(1080))
        host.layout(0, 0, 1920, 1080)
        idle()
        return host
    }

    private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)

    /** The host's parent, standing for the window: it notes each change below it that would draw the window again. */
    private class Window(host: View) : FrameLayout(host.context) {
        var redraws = 0

        init {
            addView(host, LayoutParams(1920, 1080))
        }

        override fun onDescendantInvalidated(child: View, target: View) {
            redraws++
            super.onDescendantInvalidated(child, target)
        }
    }

    /** A host at scale 2 inside a [Window], its layer ready; nothing drawn yet. */
    private fun inWindow(): Pair<FullResolutionHost, Window> {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val host = FullResolutionHost(activity, ScaleSource { 2f }, recording)
        val window = Window(host)
        activity.setContentView(window)
        window.measure(exactly(1920), exactly(1080))
        window.layout(0, 0, 1920, 1080)
        idle()
        host.onLayerReady()
        nextFrame()
        drawn.clear()
        window.redraws = 0
        return host to window
    }

    /** A change in the interface, as the content reports it to the views above it. */
    private fun FullResolutionHost.contentChanged() = onDescendantInvalidated(content, content)

    private fun nextFrame() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(17))

    /** From now on frames come as on a device, every 16 ms, rather than whenever the main thread is idle. */
    private fun framesOnTheClock() {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun FullResolutionHost.layers() = (0 until childCount).map { getChildAt(it) }.filterIsInstance<SurfaceView>()

    @Test
    fun atScaleOneThereIsNoLayer() {
        val host = laidOut(1f)
        assertNull(host.layerSize)
        assertTrue(host.drawsInWindow)
        assertTrue(host.layers().isEmpty())
    }

    @Test
    fun atScaleTwoTheLayerIsTwiceTheSize() {
        val host = laidOut(2f)
        assertEquals(IntSize(3840, 2160), host.layerSize)
        assertTrue(host.getChildAt(host.childCount - 1) is SurfaceView)
    }

    @Test
    fun theLayerCoversTheHost() {
        // Added while the host is first laid out: a layer left without a size never gets its surface.
        val host = laidOut(2f)
        val layer = host.getChildAt(host.childCount - 1)
        assertEquals(1920, layer.width)
        assertEquals(1080, layer.height)
    }

    @Test
    fun drawsInTheWindowUntilTheLayerIsReady() {
        val host = laidOut(2f)
        assertTrue(host.drawsInWindow)
        host.onLayerReady()
        assertFalse(host.drawsInWindow)
    }

    @Test
    fun theLayerIsDrawnFromTheContentAtItsOwnSize() {
        val host = laidOut(2f)
        host.onLayerReady()
        host.renderLayer()
        assertEquals(listOf(3840), drawn)
    }

    @Test
    fun theContentIsLaidOutAtTheDisplaysSize() {
        // Laid out as large as the display, and shown in the window at its size: drawn 1:1 into the layer, its text and
        // vector icons are made at the display's resolution rather than enlarged.
        val content = laidOut(2f).content
        assertEquals(3840, content.width)
        assertEquals(2160, content.height)
        assertEquals(0.5f, content.scaleX, 0f)
        assertEquals(0.5f, content.scaleY, 0f)
        assertEquals(0f, content.pivotX, 0f)
        assertEquals(0f, content.pivotY, 0f)
    }

    @Test
    fun atScaleOneTheContentIsTheWindowsSize() {
        val content = laidOut(1f).content
        assertEquals(1920, content.width)
        assertEquals(1f, content.scaleX, 0f)
    }

    @Test
    fun aNewScaleLaysTheContentOutAgain() {
        var scale = 2f
        val host = laidOut(ScaleSource { scale })
        scale = 1f
        host.rescale()
        idle()
        assertEquals(1920, host.content.width)
        assertEquals(1f, host.content.scaleX, 0f)
    }

    @Test
    fun aFailedLayerSendsDrawingBackToTheWindowForGood() {
        val host = laidOut(2f, drawer = { _, _ -> error("no surface") })
        host.onLayerReady()
        host.renderLayer()
        assertTrue(host.drawsInWindow)
        // The view tree cannot change while it is drawn: the layer goes on the next turn of the main thread.
        idle()
        assertNull(host.layerSize)
        assertTrue(host.layers().isEmpty())
        host.rescale()
        host.onLayerReady()
        assertTrue(host.drawsInWindow)
        assertTrue(host.layers().isEmpty())
    }

    // On the Shield, drawing the window as well as the layer at every change doubled the work of each frame.
    @Test
    fun whileTheLayerShowsTheContentItsChangesLeaveTheWindowAlone() {
        val (host, window) = inWindow()
        host.contentChanged()
        assertEquals(0, window.redraws)
        nextFrame()
        assertEquals(listOf(3840), drawn)
    }

    // Drawn a frame later, a turning shape changed at every frame showed only every other change.
    @Test
    fun aChangeIsDrawnAsSoonAsTheMainThreadIsFree() {
        val (host, _) = inWindow()
        framesOnTheClock()
        host.contentChanged()
        idle()
        assertEquals(listOf(3840), drawn)
    }

    @Test
    fun aChangeMadeWhileTheLayerIsDrawnWaitsForTheNextFrame() {
        lateinit var host: FullResolutionHost
        var changes = 0
        val changing = LayerDrawer { _, content ->
            drawn += content.width
            if (changes++ < 5) host.contentChanged()
        }
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        host = FullResolutionHost(activity, ScaleSource { 2f }, changing)
        activity.setContentView(host)
        host.measure(exactly(1920), exactly(1080))
        host.layout(0, 0, 1920, 1080)
        idle()
        host.onLayerReady()
        framesOnTheClock()
        host.renderLayer()
        idle()
        assertEquals(1, drawn.size)
        nextFrame()
        assertEquals(2, drawn.size)
    }

    @Test
    fun manyChangesInOneFrameDrawTheLayerOnce() {
        val (host, _) = inWindow()
        repeat(3) { host.contentChanged() }
        nextFrame()
        assertEquals(listOf(3840), drawn)
    }

    @Test
    fun whileTheWindowShowsTheContentItsChangesRedrawTheWindow() {
        val (host, window) = inWindow()
        host.onLayerGone()
        window.redraws = 0
        host.contentChanged()
        assertEquals(1, window.redraws)
        nextFrame()
        assertEquals(emptyList<Int>(), drawn)
    }

    @Test
    fun aLostLayerDrawsInTheWindowUntilItIsBack() {
        val (host, window) = inWindow()
        // The window as last drawn: the host has nothing more to show.
        window.draw(Canvas(Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)))
        assertFalse(host.isDirty)
        host.onLayerGone()
        assertTrue(host.drawsInWindow)
        // At once, not at the content's next change: until then the window would show nothing where the layer was.
        assertTrue(host.isDirty)
        host.onLayerReady()
        assertFalse(host.drawsInWindow)
    }

    /** A Shield sending 4K to its TV: the display's mode is twice the 1920 × 1080 the app is given. */
    private fun aTvAt4k() {
        val display = ApplicationProvider.getApplicationContext<Context>().getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)
        val mode = ReflectionHelpers.callConstructor(
            Display.Mode::class.java,
            ClassParameter.from(Int::class.javaPrimitiveType, display.mode.modeId),
            ClassParameter.from(Int::class.javaPrimitiveType, 3840),
            ClassParameter.from(Int::class.javaPrimitiveType, 2160),
            ClassParameter.from(Float::class.javaPrimitiveType, 60f),
        )
        ShadowDisplayManager.setSupportedModes(Display.DEFAULT_DISPLAY, mode)
    }

    /**
     * The interface is composed and measured once, at the display's size, as the window first shows it: the scale is
     * known before the host's first layout. Read then, a photo decoded for the screen was half its size for good.
     */
    @Test
    fun theDisplaysScaleIsKnownBeforeTheFirstLayout() {
        aTvAt4k()
        val scales = ArrayList<Float>()
        val widths = ArrayList<Int>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val host = FullResolutionHost(activity, DisplayModeScale, recording)
        host.setContent {
            scales += LocalDisplayScale.current
            Box(
                Modifier.fillMaxSize().layout { measurable, constraints ->
                    widths += constraints.maxWidth
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                },
            )
        }
        activity.setContentView(host)
        idle()
        assertEquals(listOf(2f), scales)
        assertEquals(listOf(host.width * 2), widths)
    }

    /** A new scale read while the host is laid out, before the content is measured again: the window shows it at its own size. */
    @Test
    fun untilTheContentIsMeasuredAgainTheWindowShowsItAtItsSize() {
        var scale = 1f
        val host = laidOut(ScaleSource { scale })
        scale = 2f
        host.layout(0, 0, 1920, 1079)
        assertEquals(host.width.toFloat(), host.content.measuredWidth * host.content.scaleX, 1f)
    }

    /** Drawn from content not yet laid out at the layer's size, the interface would cover a quarter of the screen. */
    @Test
    fun theLayerWaitsForTheContentToBeLaidOutAtItsSize() {
        var scale = 1f
        val host = laidOut(ScaleSource { scale })
        scale = 2f
        host.rescale()
        host.onLayerReady()
        host.renderLayer()
        assertEquals(emptyList<Int>(), drawn)
        assertTrue(host.drawsInWindow)
        idle()
        host.renderLayer()
        assertTrue("$drawn", drawn.isNotEmpty() && drawn.all { it == 3840 })
        assertFalse(host.drawsInWindow)
    }

    @Test
    fun aDisplayBackAt1080pRemovesTheLayer() {
        var scale = 2f
        val host = laidOut(ScaleSource { scale })
        scale = 1f
        host.rescale()
        assertNull(host.layerSize)
        assertTrue(host.drawsInWindow)
        assertTrue(host.layers().isEmpty())
    }

    // Measured at the window's size first, the whole interface was measured twice whenever it asked for a layout.
    @Test
    fun theContentIsMeasuredOnlyAtTheDisplaysSize() {
        val widths = ArrayList<Int>()
        val host = laidOut(2f)
        host.setContent {
            Box(
                Modifier.fillMaxSize().layout { measurable, constraints ->
                    widths += constraints.maxWidth
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                },
            )
        }
        // Composing it asks the window for a layout, as any change of its size does later.
        idle()
        assertEquals(listOf(3840), widths)
    }

    @Test
    fun theContentSeesTheScaleAndTheUnderlay() {
        var seenScale = 0f
        var seenUnderlay: Underlay? = null
        val host = laidOut(2f)
        host.setContent {
            seenScale = LocalDisplayScale.current
            seenUnderlay = LocalUnderlay.current
        }
        idle()
        assertEquals(2f, seenScale, 0f)
        val view = View(host.context)
        val remove = checkNotNull(seenUnderlay).place(view)
        assertSame(host.underlay, view.parent)
        remove()
        assertNull(view.parent)
    }

    @Test
    fun withoutADisplayTheScaleIsOne() =
        assertEquals(1f, DisplayModeScale.scaleOf(View(ApplicationProvider.getApplicationContext())), 0f)

    @Test
    fun theUnderlayLiesUnderTheContent() {
        val host = laidOut(2f)
        assertSame(host.underlay, host.getChildAt(0))
        assertSame(host.content, host.getChildAt(1))
        assertNotNull(host.layerSize)
    }

    @Test
    fun a1440RenderHeightGivesA2560x1440Layer() {
        val host = laidOut(2f)
        host.renderHeight = 1440
        idle()
        assertEquals(IntSize(2560, 1440), host.layerSize)
        assertEquals(2560, host.content.width)
    }

    @Test
    fun a1080RenderHeightAddsNoLayerAndDrawsInTheWindow() {
        val host = laidOut(2f)
        host.renderHeight = 1080
        idle()
        assertNull(host.layerSize)
        assertTrue(host.drawsInWindow)
        assertTrue(host.layers().isEmpty())
        assertEquals(1920, host.content.width)
    }

    @Test
    fun aNewRenderHeightWhileAttachedResizesTheLayer() {
        val host = laidOut(2f)
        host.renderHeight = 1440
        idle()
        host.renderHeight = 2160
        idle()
        assertEquals(IntSize(3840, 2160), host.layerSize)
        assertEquals(3840, host.content.width)
    }

    /**
     * The Resolution row is focused while it changes the height: the interface stays composed, so the focus stays on the
     * row, and at each frame either the window shows it or a layer drawn from it at the layer's size.
     */
    @Test
    fun aNewRenderHeightKeepsTheFocusAndAlwaysShowsTheInterface() {
        val (host, window) = inWindow()
        val row = FocusRequester()
        var rowFocused = false
        host.setContent {
            Column {
                Box(Modifier.size(FOCUSABLE_SIZE.dp).focusable())
                Box(Modifier.size(FOCUSABLE_SIZE.dp).focusRequester(row).onFocusChanged { rowFocused = it.isFocused }.focusable())
            }
        }
        idle()
        row.requestFocus()
        idle()
        assertTrue(rowFocused)
        for (height in listOf(1440, 1080, 2160)) {
            host.renderHeight = height
            idle()
            window.frame()
            assertTrue("shown at $height, before its surface", host.showsTheInterface())
            // The layer's surface at its new size, as its holder reports it.
            if (host.layerSize != null) host.onLayerReady()
            idle()
            window.frame()
            assertTrue("focused at $height", rowFocused)
            assertTrue("shown at $height", host.showsTheInterface())
        }
    }

    /** A frame of the window, as a device draws it: the listeners are told, then the views are drawn. */
    private fun Window.frame() {
        viewTreeObserver.dispatchOnDraw()
        draw(Canvas(Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)))
    }

    /** The window shows the interface, or the layer does, last drawn from the content at its own size. */
    private fun FullResolutionHost.showsTheInterface() = drawsInWindow || drawn.lastOrNull() == layerSize?.width

    /** A video may switch the TV to 1080p and back: the chosen height holds when the 4K mode returns. */
    @Test
    fun theDisplayFallingTo1080pAndBackBringsTheCappedLayerBack() {
        var scale = 2f
        val host = laidOut(ScaleSource { scale })
        host.renderHeight = 1440
        scale = 1f
        host.rescale()
        assertNull(host.layerSize)
        scale = 2f
        host.rescale()
        assertEquals(IntSize(2560, 1440), host.layerSize)
    }

    /** The screensaver sets the stored height before it shows: it is drawn at that height from its first frame. */
    @Test
    fun aRenderHeightSetBeforeAttachingIsUsedFromTheFirstLayout() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val host = FullResolutionHost(activity, ScaleSource { 2f }, recording)
        host.renderHeight = 1080
        activity.setContentView(host)
        host.measure(exactly(1920), exactly(1080))
        host.layout(0, 0, 1920, 1080)
        idle()
        assertNull(host.layerSize)
        assertTrue(host.layers().isEmpty())
    }

    @Test
    fun a4kTvOffersThreeRenderHeights() {
        aTvAt4k()
        val host = laidOut(2f)
        assertEquals(listOf(2160, 1440, 1080), host.renderHeights(listOf(2160, 1440, 1080)))
    }

    @Test
    fun a1080pTvOffersNoRenderHeight() {
        val host = laidOut(1f)
        assertEquals(emptyList<Int>(), host.renderHeights(listOf(2160, 1440, 1080)))
    }

    @Test
    fun withoutADisplayNoRenderHeightIsOffered() =
        assertEquals(emptyList<Int>(), View(ApplicationProvider.getApplicationContext()).renderHeights(listOf(2160, 1440, 1080)))

    private companion object {
        /** Any size: the boxes need one to take the focus. */
        const val FOCUSABLE_SIZE = 10
    }
}
