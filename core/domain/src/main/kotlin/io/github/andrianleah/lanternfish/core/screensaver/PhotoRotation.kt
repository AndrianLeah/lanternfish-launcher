package io.github.andrianleah.lanternfish.core.screensaver

import io.github.andrianleah.lanternfish.core.settings.MINUTES_A_DAY
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * Which photo is behind the home. Time is cut into turns of the chosen length, and each turn has its photo, worked out
 * from the clock alone: nothing is stored, and a launcher that the system restarted comes back with the same one.
 */
object PhotoRotation {
    /**
     * The photo for [now]: with [ONE_PHOTO], the one named [chosen], else the first. Otherwise every photo has a turn of
     * [minutes], in an order shuffled again each round, and never twice in a row. Portrait photos are left out, as most
     * of them would be cut off, unless there are no others. A [broken] photo, by its uri, gives its turn to the one
     * after it, and the others keep theirs.
     */
    fun pick(
        photos: List<Photo>,
        minutes: Int,
        chosen: String,
        now: ZonedDateTime,
        broken: Set<String> = emptySet(),
    ): Photo? {
        val sorted = photos.sortedBy { it.name }
        if (minutes == ONE_PHOTO) {
            val good = sorted.filter { it.uri !in broken }
            return good.firstOrNull { it.name == chosen } ?: good.firstOrNull()
        }
        val wide = sorted.filterNot { it.isPortrait }.ifEmpty { sorted }
        if (wide.isEmpty()) return null
        val turn = turn(minutes, now)
        val order = round(wide, Math.floorDiv(turn, wide.size.toLong()))
        val first = Math.floorMod(turn, wide.size.toLong()).toInt()
        return order.indices.map { order[(first + it) % order.size] }.firstOrNull { it.uri !in broken }
    }

    /** How long until the next photo's turn, in ms; null with [ONE_PHOTO]. */
    fun millisToNext(minutes: Int, now: ZonedDateTime): Long? = when (minutes) {
        ONE_PHOTO -> null
        MINUTES_A_DAY -> Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone)).toMillis()
        else -> {
            val length = minutes * 60_000L
            length - Math.floorMod(now.toInstant().toEpochMilli(), length)
        }
    }

    /** Which turn [now] is in, counted from the clock: another number, another photo. */
    fun turn(minutes: Int, now: ZonedDateTime): Long =
        if (minutes == ONE_PHOTO) 0L
        else if (minutes == MINUTES_A_DAY) now.toLocalDate().toEpochDay()
        else Math.floorDiv(now.toInstant().toEpochMilli(), minutes * 60_000L)

    /**
     * Round [n]'s order. When it would open with the photo that closed the round before, its first two change places,
     * which leaves its own last where it is. Two photos just alternate.
     */
    private fun round(photos: List<Photo>, n: Long): List<Photo> {
        if (photos.size < 3) return photos
        val order = photos.shuffled(Random(n))
        val closed = photos.shuffled(Random(n - 1)).last()
        return if (order.first() == closed) listOf(order[1], order[0]) + order.drop(2) else order
    }
}
