package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.color.ShaderPoint
import io.github.andrianleah.lanternfish.core.navigation.FocusedApp
import io.github.andrianleah.lanternfish.core.navigation.FocusedAppState
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The background as the shell shows it, following what the home writes to the focused app. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class LauncherBackgroundTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun focusedAppWriteReachesTheCard() {
        val focusedApp = FocusedApp()
        val focus = BackgroundFocus()
        rule.setContent { LauncherBackground(LauncherSettings(), running = false, focusedApp, focus) }
        rule.waitForIdle()
        assertNull(focus.card)

        val written = FocusedAppState("app.x", Argb(0xFF1E88E5.toInt()), Offset(480f, 760f))
        rule.runOnIdle { focusedApp.set(written) }
        rule.waitForIdle()
        assertEquals(written, focus.card)
        // The card's centre, in the root that the background fills.
        val root = focus.rootSize
        assertTrue(root.height > 0)
        assertEquals(ShaderPoint.of(480f, 760f, root.width.toFloat(), root.height.toFloat()), focus.point)
    }
}
