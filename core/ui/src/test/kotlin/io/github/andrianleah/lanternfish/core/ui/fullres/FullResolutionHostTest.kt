package io.github.andrianleah.lanternfish.core.ui.fullres

import android.os.Looper
import android.view.SurfaceView
import android.view.View
import android.view.View.MeasureSpec
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.IntSize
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class FullResolutionHostTest {
    private val drawn = ArrayList<Float>()
    private val recording = LayerDrawer { _, scale, _ -> drawn += scale }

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
    fun theLayerIsDrawnAtTheScale() {
        val host = laidOut(2f)
        host.onLayerReady()
        host.renderLayer()
        assertEquals(listOf(2f), drawn)
    }

    @Test
    fun aFailedLayerSendsDrawingBackToTheWindowForGood() {
        val host = laidOut(2f, drawer = { _, _, _ -> error("no surface") })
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

    @Test
    fun aLostLayerDrawsInTheWindowUntilItIsBack() {
        val host = laidOut(2f)
        host.onLayerReady()
        host.onLayerGone()
        assertTrue(host.drawsInWindow)
        host.onLayerReady()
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
}
