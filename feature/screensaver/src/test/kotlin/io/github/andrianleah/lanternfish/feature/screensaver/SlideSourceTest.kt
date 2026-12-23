package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.ui.graphics.ImageBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** The slides the screensaver goes round: planned once, planned again only after a photo fails to decode. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SlideSourceTest {
    private fun landscape(id: Long) = Photo(id, "content://media/external/images/media/$id", 1920, 1080, null)

    private val photos = listOf(landscape(1), landscape(2), landscape(3))
    private val settings = LauncherSettings(photoOrder = PhotoOrder.RANDOM)

    /** The photos that no longer decode, and every decode asked, in order. */
    private val broken = mutableSetOf<String>()
    private val decoded = mutableListOf<String>()
    private val decoder = PhotoDecoder { uri, _ ->
        decoded += uri
        if (uri in broken) null else ImageBitmap(4, 4)
    }

    /** A [Random] that counts what it is asked: the planner asks it only when it shuffles a plan. */
    private class CountingRandom(seed: Int) : Random() {
        private val random = Random(seed)
        var calls = 0
            private set

        override fun nextBits(bitCount: Int): Int {
            calls++
            return random.nextBits(bitCount)
        }
    }

    private suspend fun SlideSource.nextUris(): List<String> = next()!!.photos.map { it.photo.uri }

    @Test
    fun replansOnlyAfterAFailure() = runTest {
        val random = CountingRandom(1)
        val source = SlideSource(photos, settings, PhotoLoader(decoder), random)

        val firstRound = List(3) { source.nextUris() }
        val planned = random.calls
        assertTrue(planned > 0)
        // A new round keeps the plan: same order, no new shuffle.
        assertEquals(firstRound, List(3) { source.nextUris() })
        assertEquals(planned, random.calls)

        // A photo fails during the third round; the fourth round is planned again without it.
        broken += photos[1].uri
        repeat(2) { source.nextUris() }
        assertEquals(planned, random.calls)
        val fourthRound = List(2) { source.nextUris() }
        assertTrue(random.calls > planned)
        assertFalse(photos[1].uri in fourthRound.flatten())

        // Then the new plan is kept again.
        val replanned = random.calls
        repeat(4) { source.nextUris() }
        assertEquals(replanned, random.calls)
    }

    @Test
    fun skipsFailedPhotos() = runTest {
        broken += photos[0].uri
        val source = SlideSource(photos, settings, PhotoLoader(decoder), Random(1))

        val shown = List(9) { source.nextUris() }.flatten()

        assertFalse(photos[0].uri in shown)
        assertEquals(setOf(photos[1].uri, photos[2].uri), shown.toSet())
        // Asked once, then left out.
        assertEquals(1, decoded.count { it == photos[0].uri })
    }

    @Test
    fun givesNullWhenEveryPhotoHasFailed() = runTest {
        broken += photos.map { it.uri }
        val source = SlideSource(photos, settings, PhotoLoader(decoder), Random(1))

        assertNull(source.next())
        assertEquals(photos.map { it.uri }.toSet(), decoded.toSet())
        assertEquals(3, decoded.size)
        assertNull(source.next())
        assertEquals(3, decoded.size)
    }

    private fun portrait(id: Long) = Photo(id, "content://media/external/images/media/$id", 1080, 1920, null)

    private fun album(photos: List<Photo>, seed: Int = 1) = AlbumSource(photos, PhotoOrder.RANDOM, PhotoLoader(decoder), Random(seed))

    private suspend fun AlbumSource.nextPhotos() = next()!!.photos.map { it.photo }

    /** The wide frame has a landscape photo and the tall one a portrait, while there are some that have not been seen. */
    @Test
    fun theAlbumPutsEachPhotoWhereItFits() = runTest {
        val album = album((1L..6L).map(::landscape) + (7L..10L).map(::portrait))
        repeat(3) {
            val now = album.nextPhotos()
            assertFalse(now[AlbumFrame.WIDE.ordinal].isPortrait)
            assertTrue(now[AlbumFrame.TALL.ordinal].isPortrait)
        }
    }

    /** No photo stays from one screen to the next, nor is twice on one, whatever the folder has in it. */
    @Test
    fun theAlbumNeverShowsAPhotoTwiceInARow() = runTest {
        for (seed in 1..20) for (landscapes in 0..9) for (portraits in 0..9) {
            if (landscapes + portraits < 6) continue
            val album = album((1L..landscapes).map(::landscape) + (101L..100L + portraits).map(::portrait), seed)
            var before = emptyList<Photo>()
            repeat(12) {
                val now = album.nextPhotos()
                assertEquals("$landscapes and $portraits", 3, now.toSet().size)
                assertTrue("$landscapes and $portraits", now.none { it in before })
                before = now
            }
        }
    }

    /** All of a folder's photos show before one comes back. */
    @Test
    fun theAlbumGoesThroughTheWholeFolder() = runTest {
        val photos = (1L..7L).map(::landscape) + (8L..12L).map(::portrait)
        val album = album(photos)
        repeat(3) { assertEquals(photos.toSet(), List(4) { album.nextPhotos() }.flatten().toSet()) }
    }

    /** Photos of one kind only, or a single one: every frame has something all the same. */
    @Test
    fun theAlbumFillsItsFramesWithWhatThereIs() = runTest {
        for (few in listOf(listOf(landscape(1)), listOf(portrait(1), portrait(2)))) {
            val album = album(few)
            repeat(5) { assertEquals(3, album.next()!!.photos.size) }
        }
        broken += landscape(1).uri
        assertNull(album(listOf(landscape(1))).next())
    }

    /** The long edge every decode was asked for. */
    private val edges = mutableListOf<Int>()
    private val measuring = PhotoDecoder { _, edge ->
        edges += edge
        ImageBitmap(4, 4)
    }

    @Test
    fun openingAndWindowAskForTheFullEdge() = runTest {
        for (style in listOf(ScreensaverStyle.OPENING, ScreensaverStyle.WINDOW)) {
            edges.clear()
            val slides = slidesOf(photos, settings.copy(screensaverStyle = style), measuring, Random(1), fullEdge = 1920, albumEdge = 1370)
            slides.next()
            assertTrue(style.name, edges.isNotEmpty() && edges.all { it == 1920 })
        }
    }

    @Test
    fun albumAsksForItsEdge() = runTest {
        val mixed = photos + listOf(portrait(4), portrait(5), portrait(6))
        val slides = slidesOf(mixed, settings.copy(screensaverStyle = ScreensaverStyle.ALBUM), measuring, Random(1), fullEdge = 1920, albumEdge = 1370)
        slides.next()
        assertTrue(edges.isNotEmpty() && edges.all { it == 1370 })
    }

    @Test
    fun albumEdgeCoversTheLargestTile() {
        // A photo is drawn 3 % over its tile, and the largest tile is the one it must stay sharp in.
        val largest = Arrangements.flatten().maxOf { maxOf(it.w, it.h) }
        assertTrue(AlbumSaverTokens.PhotoEdge.value >= largest * 1.03f)
    }
}
