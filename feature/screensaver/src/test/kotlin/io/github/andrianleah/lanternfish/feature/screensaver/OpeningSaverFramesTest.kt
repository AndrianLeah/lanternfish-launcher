package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The Opening screensaver at rest changes on every second frame only, so it is drawn half as often: its badge's turn
 * and its photo's slow zoom move on the same frames. A photo opening over the one before changes on every frame.
 * (Robolectric does not draw the screen; a frame on which nothing changes is not drawn on a device either.)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class OpeningSaverFramesTest {
    @get:Rule
    val rule = createComposeRule()

    private val afternoon = ZonedDateTime.of(2026, 12, 12, 14, 30, 0, 0, ZoneId.of("Europe/Rome"))

    /** A long stay, so the zoom is still going while the frames are counted. */
    private val slideMs = 60_000

    private var show by mutableStateOf(showOf(0))

    private fun showOf(index: Int): Show {
        val photo = Photo(index.toLong(), "content://media/external/images/media/$index", 1920, 1080, null)
        return Show(LoadedSlide(listOf(LoadedPhoto(photo, ImageBitmap(4, 4), AppColorScheme(Hue.Grey)))), index)
    }

    private fun start(captions: Boolean) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val text = rememberLocalizedText()
            LauncherTheme {
                OpeningSaver(show, SaverWords(afternoon, text, h24 = true), captions, slideMs)
            }
        }
        // Past the first frames, the badge's first shape and its colours: only the slow motion is left.
        advanceFrames(240)
    }

    private fun advanceFrames(count: Int) {
        repeat(count) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
    }

    /** On how many of the next [frames] frames something changes. */
    private fun changesOver(frames: Int): Int {
        var changed = false
        val watch = Snapshot.registerApplyObserver { states, _ -> if (states.isNotEmpty()) changed = true }
        try {
            return (1..frames).count {
                changed = false
                advanceFrames(1)
                changed
            }
        } finally {
            watch.dispose()
        }
    }

    @Test
    fun atRestWithTheClockItChangesOnEverySecondFrame() {
        start(captions = true)
        val changed = changesOver(120)
        assertTrue("changed on $changed of 120 frames", changed in 58..62)
    }

    @Test
    fun atRestWithoutTheClockItChangesOnEverySecondFrame() {
        start(captions = false)
        val changed = changesOver(120)
        assertTrue("changed on $changed of 120 frames", changed in 58..62)
    }

    /** The opening takes 1.9 s: its first second changes on every frame. */
    @Test
    fun aPhotoOpensOnEveryFrame() {
        start(captions = true)
        show = showOf(1)
        val changed = changesOver(60)
        assertTrue("changed on $changed of 60 frames", changed >= 58)
    }
}
