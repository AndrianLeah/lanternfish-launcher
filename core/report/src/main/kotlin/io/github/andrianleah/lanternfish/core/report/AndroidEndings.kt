package io.github.andrianleah.lanternfish.core.report

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.app.ApplicationExitInfo
import android.content.Context
import java.io.InputStream
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** How a run ended, as far as anybody can say. */
internal sealed interface Ending {
    /** [at] the time Android gives it, if it does. One that [hung] had stopped answering before that, nobody knows when. */
    data class Crash(val trace: Trace, val at: Long?, val hung: Boolean = false) : Ending

    /** Somebody closed it, or it closed itself, or Android did where nobody watched. */
    data object Meant : Ending

    /** A TV that was unplugged looks like one that had no memory left. */
    data object Unknown : Ending
}

/**
 * Asks Android how a run ended: its list of how each process did and, for more of an error in native code, its log of crashes,
 * which lasts until the TV restarts: the TV is in its [boot]. By the process: a TV's clock may be wrong until the network sets
 * it, so the time only leaves out what ended before the run began, when another process had its number.
 */
internal class AndroidEndings(private val context: Context, private val boot: Int, private val readLog: () -> String = ::crashLog) {
    suspend fun of(run: LastRun): Ending {
        run.trace?.let { return Ending.Crash(it, run.at) }
        listed(run)?.let { return it }
        // A home starts again at once, maybe before Android has written down how it ended.
        if (run.boot == boot) {
            repeat(TRIES) {
                delay(BETWEEN)
                listed(run)?.let { return it }
            }
        }
        return Ending.Unknown
    }

    /**
     * How many runs in a row, up to the last, crashed soon after they had begun, by Android's list alone, which has when each
     * ended: one that ended soon after another had begun after that. Only those since the TV started, at [bootedAt].
     */
    fun crashesInARow(bootedAt: Long): Int =
        context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null, 0, MOST_ENDS)
            .takeWhile { it.reason in CRASHED && it.timestamp >= bootedAt }
            .zipWithNext { last, before -> last.timestamp - before.timestamp }
            .takeWhile { it <= OPENING * 1000L }.size

    /** What Android's list says, or null where the run isn't in it. */
    private fun listed(run: LastRun): Ending? {
        val info = context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null, run.pid, 1).firstOrNull()
            ?.takeIf { it.timestamp > run.at - (run.seconds + MOMENT) * 1000L } ?: return null
        val trace = when (info.reason) {
            // The run itself would have written which: it had no memory left, or no room on the disk.
            ApplicationExitInfo.REASON_CRASH -> Trace(listOf("Error not written down"))
            ApplicationExitInfo.REASON_CRASH_NATIVE -> nativeTraceOf(run) ?: Trace(listOf(SIGNALS[info.status] ?: "Signal ${info.status}"))
            // Of what an error alone gives Android may say no more than this.
            ApplicationExitInfo.REASON_SIGNALED -> SIGNALS[info.status]?.let { nativeTraceOf(run) ?: Trace(listOf(it)) }
            ApplicationExitInfo.REASON_ANR -> Trace(listOf("Not answering") + mainThread(info::getTraceInputStream))
            ApplicationExitInfo.REASON_LOW_MEMORY ->
                if (info.importance <= RunningAppProcessInfo.IMPORTANCE_VISIBLE) Trace(listOf("Closed for lack of memory")) else return Ending.Meant
            in MEANT -> return Ending.Meant
            else -> null
        }
        return trace?.let { Ending.Crash(it, info.timestamp, hung = info.reason == ApplicationExitInfo.REASON_ANR) } ?: Ending.Unknown
    }

    private fun nativeTraceOf(run: LastRun) = if (run.boot == boot) nativeTrace(readLog(), run.pid) else null

    private fun mainThread(open: () -> InputStream?): List<String> = quietly {
        open()?.bufferedReader()?.useLines { lines ->
            lines.dropWhile { !it.startsWith("\"main\"") }.drop(1).takeWhile(String::isNotBlank).mapNotNull(::placeOf).toList()
        }
    }.orEmpty()

    private companion object {
        /** Seconds that Android's time and the run's own may differ by. */
        const val MOMENT = 60

        const val TRIES = 4
        val BETWEEN = 100.milliseconds

        /** More than there can be in a row before the way out of them shows. */
        const val MOST_ENDS = 8

        val CRASHED = setOf(ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR)
        val MEANT = setOf(
            ApplicationExitInfo.REASON_USER_REQUESTED, ApplicationExitInfo.REASON_USER_STOPPED, ApplicationExitInfo.REASON_EXIT_SELF,
            ApplicationExitInfo.REASON_PERMISSION_CHANGE, ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE,
            ApplicationExitInfo.REASON_PACKAGE_UPDATED,
        )
    }
}

private val PLACE = Regex("""\s+at ([\w.$<>-]+)\((Native method|[^:()]*)(?::(\d+))?\)""")

/** `at a.b.C.m(File.java:12)` as every other place of a report is written. */
private fun placeOf(line: String): String? {
    val (place, file, number) = PLACE.matchEntire(line)?.destructured ?: return null
    return "at $place" + if (file == "Native method") ":native" else if (number.isEmpty()) "" else ":$number"
}

/** The signals of an error in native code. */
private val SIGNALS = mapOf(4 to "SIGILL", 5 to "SIGTRAP", 6 to "SIGABRT", 7 to "SIGBUS", 8 to "SIGFPE", 11 to "SIGSEGV", 31 to "SIGSYS")

/** What Android lets an app read of its log of crashes: its own. */
private fun crashLog(): String = quietly {
    val logcat = ProcessBuilder("logcat", "-b", "crash", "-d", "-v", "threadtime").redirectErrorStream(true).start()
    logcat.outputStream.close()
    logcat.inputStream.bufferedReader().use { it.readText() }
}.orEmpty()
