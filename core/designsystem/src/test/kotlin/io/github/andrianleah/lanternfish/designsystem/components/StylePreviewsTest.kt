package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class StylePreviewsTest {
    @get:Rule
    val rule = createComposeRule()

    /**
     * The screensaver's previews at the size the Shield shows them at 4K, a third of the settings' row each: the sun of
     * their landscape has a crisp edge, as everything drawn there. A small picture stretched that far left it soft.
     */
    @Test
    fun theLandscapesSunHasACrispEdgeAtTheShieldsSize() {
        rule.setContent {
            LauncherTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    ScreensaverStylePreview(ScreensaverStyle.WINDOW, h24 = true, modifier = Modifier.size(777.dp, 437.dp))
                }
            }
        }
        val picture = rule.onRoot().captureToImage().asAndroidBitmap()
        fun isSun(c: Int) = Color.red(c) > 200 && Color.green(c) > 180 && Color.blue(c) < Color.red(c) - 40
        // The photo's window is on the right: the digits on the left have colours of their own.
        val sun = (picture.width * 2 / 5 until picture.width).flatMap { x ->
            (0 until picture.height).filter { y -> isSun(picture.getPixel(x, y)) }.map { y -> x to y }
        }
        assertTrue("no sun", sun.isNotEmpty())
        val right = sun.maxOf { it.first }
        val row = (sun.minOf { it.second } + sun.maxOf { it.second }) / 2
        val centre = (sun.minOf { it.first } + right) / 2
        fun light(x: Int) = picture.getPixel(x, row).let { 0.3f * Color.red(it) + 0.59f * Color.green(it) + 0.11f * Color.blue(it) }
        val across = (centre..right + 8).map(::light)
        val fall = across.first() - across.last()
        val steepest = across.zipWithNext { a, b -> abs(a - b) }.max()
        assertTrue("the edge falls by $steepest at most in one pixel, of $fall", steepest >= fall / 2)
    }
}
