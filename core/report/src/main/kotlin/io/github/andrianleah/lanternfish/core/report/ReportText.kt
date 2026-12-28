package io.github.andrianleah.lanternfish.core.report

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * What a report says before the error: which Lanternfish Launcher on which TV and, for a crash, the [screen] that showed and how many
 * [secondsIn] it had run; without one, how it ended the [lastTime] if that is worth saying.
 */
data class Facts(
    val version: String,
    val tv: String,
    val android: String,
    val bits: Int,
    val freeMb: Int,
    val totalMb: Int,
    val screen: String?,
    val secondsIn: Int?,
    val at: LocalDateTime,
    val lastTime: String?,
)

/** The most lines of an error in a report. The page of the site shows no more. */
internal const val MOST_LINES = 200

/** And of a line, which in native code may have the types of all that it takes. */
private const val MOST_LETTERS = 200

/**
 * The report, in English for whoever gets it, a fact on each line; then the lines of [trace], [kept] of them at most. Those
 * that go, go from the middle: the first say where it broke, the last who had called.
 */
fun reportOf(facts: Facts, trace: Trace?, kept: Int = MOST_LINES): String = buildList {
    add("Lanternfish Launcher ${facts.version.onOneLine()}")
    add("TV: ${facts.tv.onOneLine()}, Android ${facts.android.onOneLine()}, ${facts.bits}-bit")
    add("Memory: ${facts.freeMb} MB free of ${"%.1f".format(Locale.ROOT, facts.totalMb / 1024f)} GB")
    facts.secondsIn?.let { add("Screen: ${facts.screen ?: "none yet"}, ${timeOf(it)} after the start") }
    add("When: ${facts.at.run { "$dayOfMonth ${MONTHS[monthValue - 1]} ${format(YEAR_AND_TIME)}" }}")
    facts.lastTime?.let { add("Last time: $it") }
    if (trace != null) {
        add("")
        addAll(trace.lines.keeping(kept).map { it.take(MOST_LETTERS) })
    }
}.joinToString("\n")

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val YEAR_AND_TIME = DateTimeFormatter.ofPattern("uuuu, HH:mm", Locale.ROOT)

private fun timeOf(seconds: Int) = when {
    seconds < 120 -> "$seconds s"
    seconds < 7_200 -> "${seconds / 60} min"
    else -> "${seconds / 3_600} h"
}

private fun List<String>.keeping(count: Int): List<String> {
    val gone = size - count
    if (gone <= 0) return this
    val last = count / 4
    return take(count - last) + "… $gone more ${if (gone == 1) "line" else "lines"}" + takeLast(last)
}

private fun String.onOneLine() = trim().replace(Regex("""\s+"""), " ")
