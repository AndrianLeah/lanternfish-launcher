package io.github.andrianleah.lanternfish.feature.screensaver

import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ScreensaverContentTest {
    @get:Rule
    val rule = createComposeRule()

    private val zone = ZoneId.of("Europe/Rome")
    private val afternoon = ZonedDateTime.of(2026, 12, 12, 14, 30, 0, 0, zone)
    private val night = ZonedDateTime.of(2026, 12, 12, 2, 0, 0, 0, zone)

    private fun landscape(id: Long) = Photo(id, "content://media/external/images/media/$id", 1920, 1080, null)
    private fun portrait(id: Long) = Photo(id, "content://media/external/images/media/$id", 1080, 1920, null)

    private val decodes = PhotoDecoder { _, _ -> ImageBitmap(4, 4) }

    private val slideMs = LauncherSettings().photoSeconds * 1000L

    private var photos by mutableStateOf<List<Photo>?>(null)

    /** The time the content reads; a test may move it while the slides run. */
    private var now = afternoon

    private fun show(
        initial: List<Photo>?,
        settings: LauncherSettings = LauncherSettings(),
        decoder: PhotoDecoder = decodes,
        start: ZonedDateTime = afternoon,
    ) {
        photos = initial
        now = start
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LauncherTheme { ScreensaverContent(photos, settings, decoder, { now }, Random(1), colourOf = { Hue.Grey }) }
        }
        settle()
    }

    /** Past the fade from one scene to the other: decoding and the first frames have run, the slide has not changed. */
    private fun settle() = advance(1_200)

    private fun advance(ms: Long) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    private fun assertPhotos(count: Int) = rule.onAllNodesWithTag(ScreensaverTags.PHOTO).assertCountEquals(count)

    private fun assertClockOnly() {
        rule.onNodeWithTag(ScreensaverTags.CLOCK).assertIsDisplayed()
        rule.onAllNodesWithTag(ScreensaverTags.PHOTO).assertCountEquals(0)
    }

    @Test
    fun showsClockWhenNoPhotos() {
        show(initial = null)
        assertClockOnly()

        photos = emptyList()
        settle()
        assertClockOnly()
    }

    @Test
    fun showsClockAtNight() {
        show(listOf(landscape(1), landscape(2)), LauncherSettings(nightClockOnly = true), start = night)
        assertClockOnly()
    }

    @Test
    fun showsPhotoByDay() {
        show(listOf(landscape(1)), LauncherSettings(nightClockOnly = true, clock = ClockFormat.H24))
        rule.onAllNodesWithTag(ScreensaverTags.PHOTO).assertCountEquals(1)
        rule.onNodeWithTag(ScreensaverTags.CLOCK).assertDoesNotExist()
        rule.onNodeWithText("14:30").assertExists()
        rule.onNodeWithTag(ScreensaverTags.style(ScreensaverStyle.OPENING)).assertExists()
    }

    @Test
    fun eachStyleShowsItsPhotosAndTheTime() {
        val all = (1L..4L).map(::landscape) + (5L..8L).map(::portrait)
        var style by mutableStateOf(ScreensaverStyle.WINDOW)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LauncherTheme { ScreensaverContent(all, LauncherSettings(screensaverStyle = style, clock = ClockFormat.H24), decodes, { afternoon }, Random(1), colourOf = { Hue.Grey }) }
        }
        settle()
        rule.onNodeWithTag(ScreensaverTags.style(ScreensaverStyle.WINDOW)).assertExists()
        assertPhotos(1)
        rule.onNodeWithText("14").assertExists()
        rule.onNodeWithText("30").assertExists()

        style = ScreensaverStyle.ALBUM
        settle()
        rule.onNodeWithTag(ScreensaverTags.style(ScreensaverStyle.ALBUM)).assertExists()
        assertPhotos(3)
        rule.onNodeWithText("14\n30").assertExists()
        // Its next arrangement has the time on one line.
        advance(slideMs)
        rule.onNodeWithText("14:30").assertExists()
        assertPhotos(3)
    }

    @Test
    fun skipsUndecodablePhoto() {
        var calls = 0
        val firstFails = PhotoDecoder { _, _ -> if (calls++ == 0) null else ImageBitmap(4, 4) }
        show(listOf(landscape(1), landscape(2)), decoder = firstFails)
        rule.onAllNodesWithTag(ScreensaverTags.PHOTO).assertCountEquals(1)
        rule.onNodeWithTag(ScreensaverTags.CLOCK).assertDoesNotExist()
    }

    @Test
    fun duoShowsTwoPhotos() {
        show(listOf(portrait(1), portrait(2)))
        rule.onAllNodesWithTag(ScreensaverTags.PHOTO).assertCountEquals(2)
    }

    @Test
    fun captionHiddenWhenOff() {
        show(listOf(landscape(1)), LauncherSettings(captions = false))
        rule.onAllNodesWithTag(ScreensaverTags.PHOTO).assertCountEquals(1)
        rule.onNodeWithText("14:30").assertDoesNotExist()
    }

    @Test
    fun preloadsNextSlideAndAdvancesAfterPhotoSeconds() {
        val decoded = mutableListOf<String>()
        show(listOf(landscape(1), landscape(2)), decoder = PhotoDecoder { uri, _ -> decoded += uri; ImageBitmap(4, 4) })
        // The slide on screen and the next one, decoded ahead; nothing more.
        assertEquals(2, decoded.size)
        assertPhotos(1)

        advance(slideMs - 2000)
        assertEquals(2, decoded.size)

        advance(2000)
        assertEquals(3, decoded.size)
        assertPhotos(1)
        // A new round does not repeat the photo just shown.
        assertNotEquals(decoded[1], decoded[2])
    }

    @Test
    fun showsClockWhenEveryPhotoFails() {
        var calls = 0
        show(listOf(landscape(1), portrait(2), portrait(3)), decoder = PhotoDecoder { _, _ -> calls++; null })
        assertClockOnly()
        assertEquals(3, calls)
    }

    @Test
    fun nightIsCheckedAtSlideChange() {
        show(
            listOf(landscape(1), landscape(2)),
            LauncherSettings(nightClockOnly = true),
            start = ZonedDateTime.of(2026, 12, 12, 23, 59, 30, 0, zone),
        )
        assertPhotos(1)

        now = ZonedDateTime.of(2026, 12, 13, 0, 0, 10, 0, zone)
        advance(slideMs / 2)
        assertPhotos(1)

        advance(slideMs / 2 + 1_000)
        assertClockOnly()

        now = ZonedDateTime.of(2026, 12, 13, 7, 0, 10, 0, zone)
        advance(slideMs + 1_000)
        assertPhotos(1)
        rule.onNodeWithTag(ScreensaverTags.CLOCK).assertDoesNotExist()
    }
}
