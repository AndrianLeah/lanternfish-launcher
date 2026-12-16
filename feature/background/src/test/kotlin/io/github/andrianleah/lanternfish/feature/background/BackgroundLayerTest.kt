package io.github.andrianleah.lanternfish.feature.background

import io.github.andrianleah.lanternfish.designsystem.components.ShapeTable
import android.content.Context
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.ui.fullres.LocalUnderlay
import io.github.andrianleah.lanternfish.core.ui.fullres.Underlay
import io.github.andrianleah.lanternfish.designsystem.LocalDisplayScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class BackgroundLayerTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(kind: Background) {
        // Not running: no GL surface or frame callback is needed to check the view is there.
        rule.setContent { BackgroundLayer(kind, BackgroundTint.Default, focus = null, gain = 1f, running = false) }
        rule.waitForIdle()
    }

    @Test
    fun noViewForBlack() {
        show(Background.BLACK)
        rule.onNodeWithTag(BackgroundTags.VIEW).assertDoesNotExist()
    }

    @Test
    fun viewForAurora() {
        show(Background.AURORA)
        rule.onNodeWithTag(BackgroundTags.VIEW).assertIsDisplayed()
    }

    @Test
    fun shadersPresent() {
        val assets = ApplicationProvider.getApplicationContext<Context>().assets
        fun read(name: String) = assets.open("shaders/$name").bufferedReader().use { it.readText() }

        val frags = assets.list("shaders").orEmpty().filter { it.endsWith(".frag") }
        val drawn = Background.entries.filter { it.isAnimated }
        assertEquals(drawn.map { BackgroundRenderer.shaderFile(it) }.toSet(), frags.toSet())
        for (name in frags) {
            val text = read(name)
            assertTrue("$name has no main", "void main" in text)
            assertTrue("$name ignores uGain", "uGain" in text || "strength()" in text)
        }
        // The shaders count the shapes themselves, and their texture has a row for each.
        assertTrue("const float SHAPES = ${ShapeTable.count}.0;" in read(BackgroundRenderer.SHAPES_FILE))
        assertTrue("common.glsl lacks uGain", "uniform float uGain;" in read(BackgroundRenderer.COMMON_FILE))
    }

    /** An underlay that keeps what is placed in it, as a host's does. */
    private class RecordingUnderlay : Underlay {
        val placed = ArrayList<View>()

        override fun place(view: View): () -> Unit {
            placed += view
            return { placed -= view }
        }
    }

    @Test
    fun underAHostTheViewGoesIntoTheUnderlay() {
        val underlay = RecordingUnderlay()
        rule.setContent {
            CompositionLocalProvider(LocalUnderlay provides underlay) {
                BackgroundLayer(Background.AURORA, BackgroundTint.Default, focus = null, gain = 1f, running = false)
            }
        }
        rule.waitForIdle()
        assertTrue(underlay.placed.single() is BackgroundView)
        rule.onNodeWithTag(BackgroundTags.VIEW).assertIsDisplayed()
    }

    @Test
    fun leavingRemovesItFromTheUnderlay() {
        val underlay = RecordingUnderlay()
        var shown by mutableStateOf(true)
        rule.setContent {
            CompositionLocalProvider(LocalUnderlay provides underlay) {
                if (shown) BackgroundLayer(Background.AURORA, BackgroundTint.Default, focus = null, gain = 1f, running = false)
            }
        }
        rule.waitForIdle()
        assertEquals(1, underlay.placed.size)
        shown = false
        rule.waitForIdle()
        assertTrue(underlay.placed.isEmpty())
    }

    @Test
    fun aNewScaleMakesANewView() {
        val underlay = RecordingUnderlay()
        var scale by mutableFloatStateOf(1f)
        rule.setContent {
            CompositionLocalProvider(LocalUnderlay provides underlay, LocalDisplayScale provides scale) {
                BackgroundLayer(Background.MOSAIC, BackgroundTint.Default, focus = null, gain = 1f, running = false)
            }
        }
        rule.waitForIdle()
        val first = underlay.placed.single()
        scale = 2f
        rule.waitForIdle()
        assertNotSame(first, underlay.placed.single())
    }
}
