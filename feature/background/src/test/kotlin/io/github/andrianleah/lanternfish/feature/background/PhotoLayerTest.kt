package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.screensaver.PhotoRotation
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.Intensity
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import io.github.andrianleah.lanternfish.core.testing.FakePhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class PhotoLayerTest {
    @get:Rule
    val rule = createComposeRule()

    private fun photo(n: Int) = Photo(n.toLong(), "content://$n", 1920, 1080, null, "$n.jpg")

    private val photos = FakePhotos(indexed = (1..4).map(::photo))
    private var settings by mutableStateOf(LauncherSettings(background = Background.PHOTO, backgroundFolder = FakePhotos.FOLDER, backgroundPhotoMinutes = 5))
    private var visible by mutableStateOf(true)
    private var running by mutableStateOf(true)
    private var now = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
    private val broken = mutableSetOf<String>()
    private val decoded = mutableListOf<String>()

    private val white = ImageBitmap(16, 9).also { Canvas(it).drawRect(0f, 0f, 16f, 9f, Paint().apply { color = Color.White }) }

    private fun show() {
        rule.setContent {
            PhotoLayer(settings, visible, running, photos, { uri, _ -> decoded += uri; white.takeIf { uri !in broken } }, { now })
        }
        rule.waitForIdle()
    }

    private fun due(list: List<Photo> = photos.indexed.value) = checkNotNull(PhotoRotation.pick(list, 5, "", now))

    private fun assertShows(photo: Photo) = rule.onNodeWithTag(BackgroundTags.photo(photo.uri)).assertExists()

    private fun nothingShows() = rule.onNodeWithTag(BackgroundTags.PHOTO).assertDoesNotExist()

    @Test
    fun theNextPhotoComesWhenItsTurnDoes() {
        show()
        val first = due()
        assertShows(first)
        now = now.plusMinutes(5)
        rule.mainClock.advanceTimeBy(5 * 60_000L)
        rule.waitForIdle()
        assertTrue(due() != first)
        assertShows(due())
        rule.onNodeWithTag(BackgroundTags.photo(first.uri)).assertDoesNotExist()
    }

    @Test
    fun theChosenPhotoStays() {
        settings = settings.copy(backgroundPhotoMinutes = ONE_PHOTO, backgroundPhoto = "3.jpg")
        show()
        assertShows(photo(3))
        now = now.plusDays(2)
        rule.mainClock.advanceTimeBy(60 * 60_000L)
        assertShows(photo(3))
    }

    /** Another screen over the home hides the photo; back on the home it is there at once, not decoded again. */
    @Test
    fun thePhotoIsKeptWhileAnotherScreenShows() {
        show()
        visible = false
        running = false
        rule.waitForIdle()
        nothingShows()
        visible = true
        running = true
        rule.waitForIdle()
        assertShows(due())
        assertEquals(listOf(due().uri), decoded)
    }

    /**
     * The screen grows to the display's size, as when the TV goes back to 4K: the photo is decoded again at its new
     * width. Decoded once at the smaller size, it stayed soft until the launcher was stopped.
     */
    @Test
    fun aLargerScreenDecodesThePhotoAgainAtItsSize() {
        val edges = mutableListOf<Int>()
        var density by mutableStateOf(Density(1f))
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides density) {
                PhotoLayer(settings, visible, running, photos, { _, edge -> edges += edge; white }, { now })
            }
        }
        rule.waitForIdle()
        density = Density(2f)
        rule.waitForIdle()
        assertEquals(listOf(1920, 3840), edges)
        assertShows(due())
    }

    /** Paused under a panel of the system's, the launcher still shows its photo. */
    @Test
    fun aPausedHomeKeepsItsPhoto() {
        show()
        running = false
        rule.waitForIdle()
        assertShows(due())
    }

    @Test
    fun aBrokenPhotoGivesItsTurnAway() {
        broken += due().uri
        show()
        val shown = checkNotNull(PhotoRotation.pick(photos.indexed.value, 5, "", now, broken))
        assertShows(shown)
        // The same one after another screen: what is broken is not forgotten in the middle of a turn.
        running = false
        visible = false
        rule.waitForIdle()
        running = true
        visible = true
        rule.waitForIdle()
        assertShows(shown)
        assertEquals(2, decoded.size)
    }

    /** When the device starts, the home is there before its storage: the photo comes as soon as it can be read. */
    @Test
    fun thePhotoComesWhenTheStorageDoes() {
        for (minutes in listOf(5, ONE_PHOTO)) {
            settings = settings.copy(backgroundPhotoMinutes = minutes)
            photos.ready.value = false
            if (minutes == 5) show() else rule.waitForIdle()
            photos.ready.value = true
            rule.mainClock.advanceTimeBy(5_000)
            rule.waitForIdle()
            rule.onNodeWithTag(BackgroundTags.PHOTO).assertExists()
        }
    }

    /** A USB drive that comes later, with the folder empty until then. */
    @Test
    fun thePhotoComesWhenTheFolderFills() {
        val all = photos.indexed.value
        photos.indexed.value = emptyList()
        show()
        nothingShows()
        rule.mainClock.advanceTimeBy(60_000)
        photos.indexed.value = all
        rule.mainClock.advanceTimeBy(60_000)
        rule.waitForIdle()
        assertShows(due())
    }

    @Test
    fun withoutPhotosTheHomeIsBlack() {
        photos.indexed.value = emptyList()
        show()
        nothingShows()
    }

    /** Even a white photo leaves the clock and the cards readable: darker under the row, and dark around the clock. */
    @Test
    fun aPhotoIsDimmed() {
        show()
        rule.mainClock.advanceTimeBy(2_000)
        val pixels = rule.onNodeWithTag(BackgroundTags.PHOTO).captureToImage().toPixelMap()
        fun at(x: Float, y: Float) = pixels[(x * (pixels.width - 1)).toInt(), (y * (pixels.height - 1)).toInt()].red
        assertEquals(0.78f * 0.86f, at(0.8f, 0.1f), 0.03f)
        assertEquals(0.30f * 0.86f, at(0.8f, 0.95f), 0.03f)
        // Where the date is.
        assertTrue(at(0.1f, 0.22f) < 0.3f)
        settings = settings.copy(intensity = Intensity.HIGH)
        rule.waitForIdle()
        val bright = rule.onNodeWithTag(BackgroundTags.PHOTO).captureToImage().toPixelMap()
        assertTrue(bright[bright.width * 4 / 5, bright.height / 10].red > 0.9f)
    }
}
