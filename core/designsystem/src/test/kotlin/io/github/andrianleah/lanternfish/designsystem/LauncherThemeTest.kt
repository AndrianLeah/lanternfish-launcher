package io.github.andrianleah.lanternfish.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.tv.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class LauncherThemeTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun designUnitIsOnePixel() {
        rule.setContent { LauncherTheme { Box(Modifier.size(100.dp).testTag("box")) } }
        val size = rule.onNodeWithTag("box").fetchSemanticsNode().size
        assertEquals(IntSize(100, 100), size)
    }

    /** The activity handles size changes itself, so the theme follows the configuration without a restart. */
    @Test
    fun densityFollowsScreenWidth() {
        var widthDp by mutableIntStateOf(960)
        rule.setContent {
            val config = Configuration(LocalConfiguration.current).apply { screenWidthDp = widthDp }
            CompositionLocalProvider(LocalConfiguration provides config) {
                LauncherTheme { Box(Modifier.size(100.dp).testTag("box")) }
            }
        }
        // 480 dp at xhdpi is 960 px: half the design width, so 100 design px take 50 px.
        widthDp = 480
        rule.waitForIdle()
        assertEquals(IntSize(50, 50), rule.onNodeWithTag("box").fetchSemanticsNode().size)
    }

    private fun densityAt(scale: Float): Float {
        var density = 0f
        rule.setContent {
            CompositionLocalProvider(LocalDisplayScale provides scale) {
                LauncherTheme { density = LocalDensity.current.density }
            }
        }
        rule.waitForIdle()
        return density
    }

    // The window is 1920 pixels wide; under a host that draws at the display's resolution the grid spans the display.
    @Test fun withoutAHostTheGridFillsTheWindow() = assertEquals(1f, densityAt(1f), 0.001f)

    @Test fun underAHostTheGridFillsTheDisplay() = assertEquals(2f, densityAt(2f), 0.001f)
}
