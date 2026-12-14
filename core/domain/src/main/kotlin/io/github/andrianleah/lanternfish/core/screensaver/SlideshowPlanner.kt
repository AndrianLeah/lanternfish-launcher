package io.github.andrianleah.lanternfish.core.screensaver

import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.PortraitMode
import kotlin.random.Random

object SlideshowPlanner {
    fun plan(
        photos: List<Photo>,
        order: PhotoOrder,
        portraits: PortraitMode,
        random: Random,
    ): List<Slide> {
        val ordered = when (order) {
            PhotoOrder.RANDOM -> photos.shuffled(random)
            PhotoOrder.NEWEST -> photos.sortedWith(
                Comparator { a, b -> compareDates(a.takenAtMillis, b.takenAtMillis, descending = true) },
            )
            PhotoOrder.OLDEST -> photos.sortedWith(
                Comparator { a, b -> compareDates(a.takenAtMillis, b.takenAtMillis, descending = false) },
            )
        }
        return when (portraits) {
            PortraitMode.SINGLE -> ordered.map { Slide.Single(it) }
            PortraitMode.PAIR -> pair(ordered)
        }
    }

    /** Undated photos go last in both directions. */
    private fun compareDates(a: Long?, b: Long?, descending: Boolean): Int = when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        descending -> b.compareTo(a)
        else -> a.compareTo(b)
    }

    private fun pair(ordered: List<Photo>): List<Slide> {
        val used = mutableSetOf<Int>()
        val slides = mutableListOf<Slide>()
        for ((i, photo) in ordered.withIndex()) {
            if (i in used) continue
            if (!photo.isPortrait) {
                slides += Slide.Single(photo)
                continue
            }
            val partner = (i + 1 until ordered.size).firstOrNull { it !in used && ordered[it].isPortrait }
            if (partner == null) {
                slides += Slide.Single(photo)
            } else {
                used += partner
                slides += Slide.Duo(photo, ordered[partner])
            }
        }
        return slides
    }
}
