package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.icons.IconSource
import io.github.andrianleah.lanternfish.core.icons.LargeIcon
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalDisplayScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A picture icon drawn large on a 4K display takes a copy made at that size; small, it keeps the one it has. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class IconArtTest {
    @get:Rule val rule = createComposeRule()

    private val small = ImageBitmap(256, 256)

    /** The sizes the large copy was asked at. */
    private val asked = mutableListOf<Int>()
    private var art: IconArt? = null

    /** Shows a picture icon drawn at [large] on a display at twice the window's size; [loads] is whether its copy loads. */
    private fun show(large: Dp = Dp.Unspecified, loads: Boolean = true) {
        val source = IconSource.Picture(
            small,
            LargeIcon { px ->
                asked += px
                if (loads) ImageBitmap(px, px) else null
            },
        )
        rule.setContent {
            // As under a host: the display is twice the window, and the theme lays its grid out at the display's size,
            // 1 dp to 2 pixels.
            CompositionLocalProvider(LocalDisplayScale provides 2f) {
                LauncherTheme {
                    art = rememberIconArt(source, large)
                }
            }
        }
        rule.waitForIdle()
    }

    private fun drawn() = (art as PictureArt).bitmap

    @Test
    fun aLargeIconLoadsItsLargeCopy() {
        show(large = 390.dp)
        assertEquals(listOf(780), asked)
        assertEquals(780, drawn().width)
    }

    @Test
    fun withoutALargeSizeNothingIsLoaded() {
        show()
        assertTrue(asked.isEmpty())
        assertEquals(256, drawn().width)
    }

    @Test
    fun aSmallEnoughSizeLoadsNothing() {
        // 200 display pixels: the small copy's 256 are enough.
        show(large = 100.dp)
        assertTrue(asked.isEmpty())
        assertEquals(256, drawn().width)
    }

    @Test
    fun aFailedLargeCopyKeepsTheSmallOne() {
        show(large = 390.dp, loads = false)
        assertEquals(listOf(780), asked)
        assertEquals(256, drawn().width)
    }
}
