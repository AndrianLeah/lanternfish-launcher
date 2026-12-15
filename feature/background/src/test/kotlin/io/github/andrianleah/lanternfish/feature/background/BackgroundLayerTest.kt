package io.github.andrianleah.lanternfish.feature.background

import io.github.andrianleah.lanternfish.designsystem.components.ShapeTable
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
import io.github.andrianleah.lanternfish.core.settings.Background
import org.junit.Assert.assertEquals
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
}
