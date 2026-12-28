package io.github.andrianleah.lanternfish.core.report

import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The TV, and its memory now. */
internal class Device(val tv: String, val android: String, val bits: Int, val freeMb: Int, val totalMb: Int)

/**
 * The report of the run [before] this one, if it crashed, and the last crash there was, each kept in [folder] as the link that
 * carries it; and whether the home keeps closing, of which [count] is told as it changes: where there isn't [hasRoom] to write that
 * down, Android says how many [crashesInARow] there were. What takes time is done in the
 * [background], from the start where the run ended on the screen or with an error, else when Settings asks.
 */
class AndroidReports internal constructor(
    private val folder: File,
    private val before: LastRun?,
    private val version: String,
    private val device: () -> Device,
    private val endingOf: suspend (LastRun) -> Ending,
    private val count: (Int) -> Unit,
    private val hasRoom: Boolean,
    private val crashesInARow: () -> Int,
    private val links: () -> ReportLinks,
    private val clock: () -> Long,
    private val background: CoroutineScope,
) : Reports {
    /** The last crash, once it was shown or needn't be, for as long as its version runs; and before that. */
    private val kept = File(folder, "last")
    private val toCome = File(folder, "new")

    /** There from when a notice is about to show until it has. */
    private val trying = File(folder, "trying")

    /** The kinds of crash that were shown, a line for each. */
    private val seen = File(folder, "seen")

    private val crash = MutableStateFlow<Report?>(null)
    private var showing: Notice? = null
    private var lastTime: String? = null

    /** How many runs in a row have crashed as the home opened. */
    @Volatile private var closings = before.closingsFor(version)

    /** Whether the home may open however often it closed: somebody chose so, or the page that asks them failed, shown or not. */
    @Volatile private var mayOpen = trying.exists()
    private val keepsClosing get() = closings >= TOO_MANY && !mayOpen

    override var waiting = before?.endedBadly == true || toCome.exists() || keepsClosing || !hasRoom
        private set

    private val looked = background.async(start = if (waiting) CoroutineStart.DEFAULT else CoroutineStart.LAZY) { look() }

    override val last: StateFlow<Report?>
        get() = crash.also { looked.start() }

    private suspend fun look() {
        if (trying.exists()) {
            // It was about to show and never did: whatever stopped it, this start isn't stopped too.
            seenNow()
        }
        // Android may not answer: what looks for a crash must not be one.
        quietly { before?.takeIf { it.endedBadly }?.let { hearOf(it) } }
        if (!hasRoom) quietly { closings = maxOf(closings, crashesInARow()) }
        val next = read(toCome) ?: null.also { toCome.delete() } // One that can't be read isn't waited for again.
        if (crash.value == null) crash.value = (next ?: read(kept)?.takeIf { it.version == version })?.report
        trying.delete()
    }

    private suspend fun hearOf(run: LastRun) {
        when (val ending = endingOf(run)) {
            is Ending.Crash -> {
                val at = ending.at ?: run.at
                // The run wrote its seconds down a moment before; much more than a moment is a clock that was set meanwhile.
                val more = ((at - run.at) / 1000).takeIf { it in 0..MOMENT.inWholeSeconds } ?: 0
                val ran = run.seconds + more.toInt()
                if (run.onScreen && run.screen == Notice.KeepsClosing.SCREEN) mayOpen = true
                val alive = if (ending.hung) run.seconds else ran
                if (run.onScreen && run.home != null) counted(if (alive - run.home <= OPENING) closings + 1 else 0)
                keep(run, ran, ending.trace, at)
            }
            Ending.Unknown -> if (run.version == version) {
                lastTime = "stopped ${run.screen?.let { "on $it" } ?: "before its first screen"}, no error found"
            }
            Ending.Meant -> if (run.home != null) counted(0)
        }
    }

    private fun counted(now: Int) {
        closings = now
        count(now)
    }

    private fun keep(run: LastRun, ran: Int, trace: Trace, at: Long) {
        val tv = device()
        val facts = Facts(run.version, tv.tv, tv.android, tv.bits, run.freeMb, tv.totalMb, run.screen, ran, localTime(at), lastTime = null)
        val found = Kept(kindOf(run, trace), Report(links().of(facts, trace), Instant.ofEpochMilli(at)))
        crash.value = found.report
        writing {
            if (trying.exists() || found.kind in kindsSeen()) {
                toCome.delete()
                kept.writeWhole(found.text)
            } else {
                toCome.writeWhole(found.text)
            }
        }
    }

    override suspend fun toShow(): Notice? {
        if (!waiting) return null
        showing?.let { return it }
        var notice: Notice? = null
        try {
            notice = withTimeoutOrNull(MOST) {
                looked.await()
                background.async { next()?.takeIf { writing { trying.writeText("") } } }.await()
            } ?: Notice.KeepsClosing.takeIf { keepsClosing } // Too late or not written down, it is still the only way out.
        } finally {
            if (notice == null) {
                background.launch {
                    looked.await()
                    trying.delete() // It was ready too late, or nobody waited for it: that says nothing against it.
                }
            }
        }
        showing = notice
        waiting = notice != null
        return notice
    }

    private fun next(): Notice? = read(toCome)?.let { Notice.Crash(it.report) } ?: Notice.KeepsClosing.takeIf { keepsClosing }

    override fun shown(notice: Notice) {
        background.launch {
            if (notice is Notice.Crash) seenNow()
            trying.delete()
        }
    }

    override fun left(notice: Notice) {
        shown(notice)
        if (notice == Notice.KeepsClosing) mayOpen = true
        showing = null
        waiting = keepsClosing
    }

    override suspend fun now(): Report {
        looked.await()
        return background.async {
            val tv = device()
            val facts = Facts(version, tv.tv, tv.android, tv.bits, tv.freeMb, tv.totalMb, screen = null, secondsIn = null, localTime(clock()), lastTime)
            Report(links().of(facts, trace = null), crashedAt = null)
        }.await()
    }

    /** What was to come has been. On a full disk its kind may be forgotten, but it goes all the same, or every start would show it. */
    private fun seenNow() {
        val one = read(toCome) ?: return
        writing { Files.move(toCome.toPath(), kept.toPath(), StandardCopyOption.REPLACE_EXISTING) }
        toCome.delete()
        writing { seen.writeWhole((kindsSeen() + one.kind).takeLast(MOST_KINDS).joinToString("\n")) }
    }

    private fun kindsSeen(): List<String> = quietly { if (seen.exists()) seen.readLines() else null }.orEmpty()

    /** Whether it could be: a disk may be full. */
    private inline fun writing(what: () -> Unit): Boolean = try {
        folder.mkdirs()
        what()
        true
    } catch (_: IOException) {
        false
    }

    private companion object {
        val MOST = 1.seconds
        val MOMENT = 60.seconds
        const val MOST_KINDS = 50

        /** So many crashes in a row as the home opened are no chance. */
        const val TOO_MANY = 2
    }
}

/** On the screen to its end, or with an error. */
internal val LastRun.endedBadly get() = onScreen || trace != null

private fun localTime(at: Long) = LocalDateTime.ofInstant(Instant.ofEpochMilli(at), ZoneId.systemDefault())

/**
 * The same error in the same place, in the same version. The place is where it stopped and the few that had called it: every
 * error that native code gives up on stops in the same one. What it says of itself changes: which index, how many bytes.
 */
private fun kindOf(run: LastRun, trace: Trace): String {
    val places = trace.lines.filter { it.startsWith("at ") }.take(PLACES_OF_KIND)
    return (listOf(run.version, trace.lines.first().substringBefore(": ")) + places).joinToString(" ")
}

private const val PLACES_OF_KIND = 5

/** A crash as it is written down: its [kind], when, and the link, which has all the rest. */
private class Kept(val kind: String, val report: Report) {
    val version get() = kind.substringBefore(' ')
    val text get() = "$FORM\n$kind\n${report.crashedAt?.toEpochMilli()}\n${report.link}"
}

private const val FORM = "1"

private fun read(file: File): Kept? = quietly {
    val (form, kind, at, link) = file.readLines()
    if (form == FORM) Kept(kind, Report(link, Instant.ofEpochMilli(at.toLong()))) else null
}

/** Bytes: with less, the few small files may not be written. */
private const val ROOM = 1L shl 20

/** The reports of the app whose [run] this is, of the [version] that runs. */
fun reportsOf(context: Context, run: RunWatch, version: String): Reports {
    val endings = AndroidEndings(context, bootOf(context))
    return AndroidReports(
        folder = reportFolder(context),
        before = run.notes.before,
        version = version,
        device = {
            val memory = memoryOf(context)
            Device(
                tv = "${Build.MANUFACTURER} ${Build.MODEL}", android = Build.VERSION.RELEASE, bits = if (Process.is64Bit()) 64 else 32,
                freeMb = memory.availMem.inMb(), totalMb = memory.totalMem.inMb(),
            )
        },
        endingOf = endings::of,
        count = {
            run.notes.closings(it)
            run.notes.save()
        },
        hasRoom = context.noBackupFilesDir.usableSpace >= ROOM,
        crashesInARow = { endings.crashesInARow(bootedAt = System.currentTimeMillis() - SystemClock.elapsedRealtime()) },
        links = { ReportLinks(context.assets.open("words-1.txt").use { it.readBytes() }) },
        clock = System::currentTimeMillis,
        background = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1)),
    )
}
