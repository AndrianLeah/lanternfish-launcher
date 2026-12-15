package io.github.andrianleah.lanternfish.core.screensaver

import io.github.andrianleah.lanternfish.core.settings.BACKGROUND_PHOTO_MINUTES
import io.github.andrianleah.lanternfish.core.settings.MINUTES_A_DAY
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PhotoRotationTest {
    private val start = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, ZoneId.of("Europe/Rome"))

    private fun photo(n: Int, portrait: Boolean = false) =
        Photo(n.toLong(), "content://$n", if (portrait) 10 else 20, if (portrait) 20 else 10, null, "%02d.jpg".format(n))

    private fun pick(photos: List<Photo>, minutes: Int, now: ZonedDateTime, chosen: String = "") =
        PhotoRotation.pick(photos, minutes, chosen, now)

    @Test
    fun aPhotoStaysForItsWholeTurn() {
        val photos = (1..8).map { photo(it) }
        val first = pick(photos, 15, start)
        assertEquals(first, pick(photos, 15, start.plusMinutes(14).plusSeconds(59)))
        assertNotEquals(first, pick(photos, 15, start.plusMinutes(15)))
        // Worked out from the clock: the order the photos are listed in, and a restart, change nothing.
        assertEquals(first, pick(photos.reversed(), 15, start))
    }

    @Test
    fun everyPhotoHasItsTurnAndNoneComesTwiceInARow() {
        for (size in 2..7) {
            val photos = (1..size).map { photo(it) }
            for (minutes in BACKGROUND_PHOTO_MINUTES) {
                val shown = (0 until size * 60L).map { pick(photos, minutes, start.plusMinutes(it * minutes)) }
                shown.zipWithNext().forEach { (a, b) -> assertNotEquals("$size photos, $minutes min", a, b) }
                // Any two whole rounds' worth of turns hold a whole round.
                assertEquals(photos.toSet(), shown.take(size * 2).toSet())
            }
        }
    }

    @Test
    fun aNewPhotoADayComesAtMidnight() {
        val photos = (1..5).map { photo(it) }
        val today = pick(photos, MINUTES_A_DAY, start)
        assertEquals(today, pick(photos, MINUTES_A_DAY, start.withHour(0)))
        assertEquals(today, pick(photos, MINUTES_A_DAY, start.withHour(23).withMinute(59)))
        assertNotEquals(today, pick(photos, MINUTES_A_DAY, start.plusDays(1).withHour(0)))
        assertEquals(14 * 3_600_000L, PhotoRotation.millisToNext(MINUTES_A_DAY, start))
    }

    @Test
    fun theNextTurnIsCountedFromTheClock() {
        assertEquals(15 * 60_000L, PhotoRotation.millisToNext(15, start))
        assertEquals(60_000L, PhotoRotation.millisToNext(15, start.plusMinutes(14)))
        assertNull(PhotoRotation.millisToNext(ONE_PHOTO, start))
    }

    @Test
    fun onePhotoIsTheChosenOneOrTheFirst() {
        val photos = listOf(photo(3), photo(1), photo(2, portrait = true))
        assertEquals("02.jpg", pick(photos, ONE_PHOTO, start, "02.jpg")?.name)
        assertEquals("01.jpg", pick(photos, ONE_PHOTO, start, "gone.jpg")?.name)
        assertEquals("02.jpg", pick(photos, ONE_PHOTO, start.plusDays(3), "02.jpg")?.name)
    }

    /** A photo that cannot be drawn gives its turn to the next one; every other photo keeps its own. */
    @Test
    fun aBrokenPhotoChangesOnlyItsOwnTurn() {
        val photos = (1..6).map { photo(it) }
        val broken = setOf(photos[2].uri)
        for (i in 0L..40L) {
            val now = start.plusMinutes(i * 5)
            val usual = pick(photos, 5, now)
            val shown = PhotoRotation.pick(photos, 5, "", now, broken)
            if (usual == photos[2]) assertTrue(shown != null && shown != usual) else assertEquals(usual, shown)
        }
        assertNull(PhotoRotation.pick(photos, 5, "", start, photos.map { it.uri }.toSet()))
        assertEquals(photos[0], PhotoRotation.pick(photos, ONE_PHOTO, photos[2].name, start, broken))
    }

    @Test
    fun portraitsComeOnlyWhenThereIsNothingElse() {
        val mixed = listOf(photo(1), photo(2, portrait = true), photo(3))
        val shown = (0L..20L).mapNotNull { pick(mixed, 5, start.plusMinutes(it * 5)) }
        assertTrue(shown.none { it.isPortrait })
        assertEquals("02.jpg", pick(listOf(photo(2, portrait = true)), 5, start)?.name)
        assertNull(pick(emptyList(), 5, start))
        assertNull(pick(emptyList(), ONE_PHOTO, start))
    }
}
