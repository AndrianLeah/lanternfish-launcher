package io.github.andrianleah.lanternfish.core.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.andrianleah.lanternfish.core.text.LastUsed
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * These tests run on SDK 36, not the module's SDK 30: Robolectric's SDK 30 stand-in for ICU returns the skeleton
 * from `DateFormat.getBestDateTimePattern` instead of the locale's pattern, so it cannot check the word order. The
 * patterns themselves are Android's own, so the SDK 30 pin of the other tests loses nothing here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizedTextTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val taken = LocalDate.of(2025, 8, 14)

    private fun text(): LocalizedText = localizedText(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun englishTexts() {
        val t = text()
        assertEquals("Monday, December 14", t.homeDate(monday))
        assertEquals("today, 15:04", t.lastUsed(LastUsed.Today(LocalTime.of(15, 4)), h24 = true))
        assertEquals("today, 3:04", t.lastUsed(LastUsed.Today(LocalTime.of(15, 4)), h24 = false))
        assertEquals("yesterday, 15:04", t.lastUsed(LastUsed.Yesterday(LocalTime.of(15, 4)), h24 = true))
        assertEquals("March 2", t.lastUsed(LastUsed.ThisYear(LocalDate.of(2026, 3, 2)), h24 = true))
        assertEquals("December 14, 2025", t.lastUsed(LastUsed.Older(LocalDate.of(2025, 12, 14)), h24 = true))
        assertEquals("August 2025", t.monthYear(taken))
        assertEquals("December 14", t.day(monday))
        assertEquals("Dec 14", t.shortDay(monday))
        assertEquals("1.5 GB", t.bytes(1_610_612_736))
    }

    @Test
    @Config(qualifiers = "it-rIT")
    fun italianTexts() {
        val t = text()
        assertEquals("Lunedì 14 dicembre", t.homeDate(monday))
        assertEquals("oggi, 15:04", t.lastUsed(LastUsed.Today(LocalTime.of(15, 4)), h24 = true))
        assertEquals("ieri, 15:04", t.lastUsed(LastUsed.Yesterday(LocalTime.of(15, 4)), h24 = true))
        assertEquals("2 marzo", t.lastUsed(LastUsed.ThisYear(LocalDate.of(2026, 3, 2)), h24 = true))
        assertEquals("14 dicembre 2025", t.lastUsed(LastUsed.Older(LocalDate.of(2025, 12, 14)), h24 = true))
        assertEquals("agosto 2025", t.monthYear(taken))
        assertEquals("14 dicembre", t.day(monday))
        assertEquals("14 dic", t.shortDay(monday))
        assertEquals("1,5 GB", t.bytes(1_610_612_736))
    }

    @Test
    @Config(qualifiers = "de-rDE")
    fun germanTexts() {
        val t = text()
        assertEquals("Montag, 14. Dezember", t.homeDate(monday))
        assertEquals("heute, 15:04", t.lastUsed(LastUsed.Today(LocalTime.of(15, 4)), h24 = true))
        assertEquals("1,5 GB", t.bytes(1_610_612_736))
    }

    /** Swedish is not a language of the interface: it shows English, so the dates and sizes are English too. */
    @Test
    @Config(qualifiers = "sv-rSE")
    fun swedishDeviceFormatsInEnglish() {
        val t = text()
        assertEquals("Monday, December 14", t.homeDate(monday))
        assertEquals("1.5 GB", t.bytes(1_610_612_736))
    }

    @Test
    fun dayPeriodOnlyOnA12HourClock() {
        val t = text()
        assertEquals("12:00 AM", t.timeWithDayPeriod(LocalTime.MIDNIGHT, h24 = false))
        assertEquals("7:00 AM", t.timeWithDayPeriod(LocalTime.of(7, 0), h24 = false))
        assertEquals("12:30 PM", t.timeWithDayPeriod(LocalTime.of(12, 30), h24 = false))
        assertEquals("00:00", t.timeWithDayPeriod(LocalTime.MIDNIGHT, h24 = true))
    }
}
