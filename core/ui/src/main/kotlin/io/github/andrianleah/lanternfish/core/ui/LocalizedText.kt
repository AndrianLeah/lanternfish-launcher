package io.github.andrianleah.lanternfish.core.ui

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.andrianleah.lanternfish.core.text.ByteText
import io.github.andrianleah.lanternfish.core.text.ClockText
import io.github.andrianleah.lanternfish.core.text.LastUsed
import java.text.DateFormatSymbols
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Dates, times and sizes as text, in the language the strings resolved to. The word order comes from the locale's
 * own pattern for each skeleton; view models and readers pass values, and this turns them into text.
 *
 * [locale] is the language the interface shows, not the device's: a German device shows the English strings, so its
 * dates are English too.
 */
class LocalizedText(val locale: Locale, private val resources: Resources) {
    private fun format(date: LocalDate, skeleton: String): String =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(date)

    /** "Monday, December 14" or "Lunedì 14 dicembre", capitalised. */
    fun homeDate(d: LocalDate): String =
        format(d, "EEEEdMMMM").replaceFirstChar { it.titlecase(locale) }

    /** "August 2025" or "agosto 2025". */
    fun monthYear(d: LocalDate): String = format(d, "MMMMy")

    /** "today, 15:04", "yesterday, 15:04", "March 2" or "December 14, 2025", in the words of [locale]. */
    fun lastUsed(v: LastUsed, h24: Boolean): String = when (v) {
        is LastUsed.Today -> resources.getString(R.string.last_used_today, ClockText.time(v.time, h24))
        is LastUsed.Yesterday -> resources.getString(R.string.last_used_yesterday, ClockText.time(v.time, h24))
        is LastUsed.ThisYear -> format(v.date, "dMMMM")
        is LastUsed.Older -> format(v.date, "dMMMMy")
    }

    /**
     * [t] with its day period on a 12-hour clock ("12:00 AM"), plain on a 24-hour one ("00:00"): for spans such as
     * the night hours, where "12:00 – 7:00" alone would be ambiguous. The clock itself shows no marker.
     */
    fun timeWithDayPeriod(t: LocalTime, h24: Boolean): String {
        val time = ClockText.time(t, h24)
        if (h24) return time
        val (am, pm) = DateFormatSymbols.getInstance(locale).amPmStrings
        return "$time ${if (t.hour < 12) am else pm}"
    }

    /** The date of [today], then " · " and the month and year of [takenAt] when it is known. */
    fun caption(today: LocalDate, takenAt: LocalDate?): String {
        val date = homeDate(today)
        return if (takenAt == null) date else "$date · ${monthYear(takenAt)}"
    }

    /** "1.5 GB" or "1,5 GB". */
    fun bytes(n: Long): String = ByteText.format(n, locale)

    /** "2.7 MB" or "2,7 MB", for a download's progress. */
    fun megabytes(n: Long): String = ByteText.megabytes(n, locale)
}

/**
 * The [LocalizedText] of [context]'s resources. Its locale is the configuration's when that has the language the
 * strings resolved to (`ui_language`), else that language itself.
 */
fun localizedText(context: Context): LocalizedText {
    val resources = context.resources
    val configured = resources.configuration.locales[0]
    val language = resources.getString(R.string.ui_language)
    val locale = if (configured.language == language) configured else Locale.forLanguageTag(language)
    return LocalizedText(locale, resources)
}

/** [localizedText] for the composition, made again when the configuration changes. */
@Composable
fun rememberLocalizedText(): LocalizedText {
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    return remember(configuration) { localizedText(context) }
}
