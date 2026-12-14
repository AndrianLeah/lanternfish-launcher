package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.ui.graphics.ImageBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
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
    private val decoder = PhotoDecoder { uri ->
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
        val source = SlideSource(photos, settings, decoder, random)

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
        val source = SlideSource(photos, settings, decoder, Random(1))

        val shown = List(9) { source.nextUris() }.flatten()

        assertFalse(photos[0].uri in shown)
        assertEquals(setOf(photos[1].uri, photos[2].uri), shown.toSet())
        // Asked once, then left out.
        assertEquals(1, decoded.count { it == photos[0].uri })
    }

    @Test
    fun givesNullWhenEveryPhotoHasFailed() = runTest {
        broken += photos.map { it.uri }
        val source = SlideSource(photos, settings, decoder, Random(1))

        assertNull(source.next())
        assertEquals(photos.map { it.uri }.toSet(), decoded.toSet())
        assertEquals(3, decoded.size)
        assertNull(source.next())
        assertEquals(3, decoded.size)
    }
}
