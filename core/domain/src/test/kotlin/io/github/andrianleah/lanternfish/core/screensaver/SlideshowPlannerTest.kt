package io.github.andrianleah.lanternfish.core.screensaver

import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.PortraitMode
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class SlideshowPlannerTest {
    private fun land(id: Long, at: Long? = null) = Photo(id, "u$id", 200, 100, at)
    private fun port(id: Long, at: Long? = null) = Photo(id, "u$id", 100, 200, at)

    private fun ids(slides: List<Slide>) = slides.map {
        when (it) {
            is Slide.Single -> it.photo.id.toString()
            is Slide.Duo -> "${it.left.id}+${it.right.id}"
        }
    }

    @Test
    fun newestPutsUndatedLast() {
        val photos = listOf(land(1, 10), land(2, null), land(3, 30), land(4, 20))
        val plan = SlideshowPlanner.plan(photos, PhotoOrder.NEWEST, PortraitMode.SINGLE, Random(0))
        assertEquals(listOf("3", "4", "1", "2"), ids(plan))
        val old = SlideshowPlanner.plan(photos, PhotoOrder.OLDEST, PortraitMode.SINGLE, Random(0))
        assertEquals(listOf("1", "4", "3", "2"), ids(old))
    }

    @Test
    fun randomIsSeeded() {
        val photos = (1L..20L).map { land(it) }
        val a = SlideshowPlanner.plan(photos, PhotoOrder.RANDOM, PortraitMode.SINGLE, Random(42))
        val b = SlideshowPlanner.plan(photos, PhotoOrder.RANDOM, PortraitMode.SINGLE, Random(42))
        assertEquals(a, b)
    }

    @Test
    fun pairsPortraits() {
        val photos = listOf(land(1), port(2), land(3), port(4), port(5))
        val plan = SlideshowPlanner.plan(photos, PhotoOrder.OLDEST, PortraitMode.PAIR, Random(0))
        assertEquals(listOf("1", "2+4", "3", "5"), ids(plan))
    }

    @Test
    fun singleModeNeverPairs() {
        val photos = listOf(port(1), port(2), port(3))
        val plan = SlideshowPlanner.plan(photos, PhotoOrder.OLDEST, PortraitMode.SINGLE, Random(0))
        assertEquals(listOf("1", "2", "3"), ids(plan))
    }
}
