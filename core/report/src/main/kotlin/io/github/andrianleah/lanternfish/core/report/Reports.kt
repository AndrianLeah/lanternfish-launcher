package io.github.andrianleah.lanternfish.core.report

import java.time.Instant
import kotlinx.coroutines.flow.StateFlow

/** What Lanternfish Launcher can say of a crash or of itself, for a person to send. Nothing leaves the TV by itself. */
interface Reports {
    /** Whether [toShow] may have something, known at once: a start after a run that ended as it should waits for nothing. */
    val waiting: Boolean

    /** The last crash, until another takes its place or the version changes. */
    val last: StateFlow<Report?>

    /** What to show before the home, the same until it is [left], and then the next; null once the home may open. It takes a second at most. */
    suspend fun toShow(): Notice?

    /** It is on the screen: at the next start a crash of this kind isn't shown by itself again. Said twice it is as once. */
    fun shown(notice: Notice)

    /** Whoever watches went on, even before it was [shown]. */
    fun left(notice: Notice)

    /** One with no crash in it, for any other problem. */
    suspend fun now(): Report
}

/** What a start shows before the home. */
sealed interface Notice {
    /** A crash that hasn't been shown, of a kind that hasn't been. */
    data class Crash(val report: Report) : Notice

    /** The home crashed as it opened, more than once in a row: opened again, it may well do the same. */
    data object KeepsClosing : Notice {
        /** What a report calls its page. A crash there lets the home open again. */
        const val SCREEN = "Keeps closing"
    }
}

/** A [link] that carries a report to a phone, and when what it tells of happened, if that is a crash. */
class Report(val link: String, val crashedAt: Instant?)
