package io.github.andrianleah.lanternfish.core.report

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * How a run was when it last wrote: in which [boot] of the TV, the [screen] that showed, for how many [seconds] it had run, how
 * much memory was free, and whether it was [onScreen]. With a [trace] an error closed it.
 */
data class LastRun(
    val pid: Int,
    val version: String,
    val boot: Int,
    val screen: String?,
    val seconds: Int,
    val freeMb: Int,
    val at: Long,
    val onScreen: Boolean,
    /** At which of its seconds the home last came in, while that is the screen that shows. */
    val home: Int?,
    /** How many runs in a row, up to the one before, crashed as the home opened: none once it stayed, or was left. */
    val closings: Int,
    val trace: Trace?,
)

/** For how many seconds the home is opening: a crash after that has another cause. */
internal const val OPENING = 30

/** Those that a run of [version] begins with. */
internal fun LastRun?.closingsFor(version: String) = if (this?.version == version) closings else 0

/**
 * What this run writes down for the next, in one small file of [folder]; and what the last one did, in [before]. Reading and
 * writing never fail: what can't be read is as if it weren't there. Called from several threads, and only [save] and
 * [crashed] wait for the disk.
 */
class RunNotes(
    private val folder: File,
    private val now: () -> Long,
    private val elapsed: () -> Long,
) {
    private val file = File(folder, "run")

    /** Held while the file is written. Whoever holds it may take this object's own lock, never the other way round. */
    private val writing = Any()
    private var run: LastRun? = null
    private var began = 0L
    private var hasShown = false

    /** The last run that showed anything, once this one has begun. */
    var before: LastRun? = null
        private set

    @Synchronized
    fun begin(pid: Int, version: String, boot: Int) {
        before = quietly { read(file.readText()) }
        began = elapsed()
        run = LastRun(
            pid, version, boot, screen = null, seconds = 0, freeMb = 0, at = now(), onScreen = false, home = null,
            closings = before.closingsFor(version), trace = null,
        )
    }

    /** Something of the launcher is about to show: the home comes in anew, if that was there. */
    fun shown() = change { if (it.onScreen) it else it.copy(onScreen = true, home = it.home?.let { _ -> it.seconds }) }

    /** A screen shows, by its [name] alone; the [home] itself, or another. */
    fun screen(name: String, home: Boolean = false) = change {
        it.copy(screen = name, onScreen = true, home = if (home) it.home ?: it.seconds else null)
    }

    fun memory(freeMb: Int) = change { it.copy(freeMb = freeMb) }

    /** [count] runs in a row have crashed as the home opened. */
    fun closings(count: Int) = change { it.copy(closings = count) }

    /** Nothing of the launcher shows any more: a home that was left alive has opened well. */
    fun left() = change { it.copy(onScreen = false, closings = if (it.home != null) 0 else it.closings) }

    /** An error closes the app: it is written down at once, and nothing after it. */
    fun crashed(trace: Trace, freeMb: Int) {
        change { it.copy(trace = trace, freeMb = freeMb) }
        save()
    }

    @Synchronized
    private fun change(to: (LastRun) -> LastRun) {
        val before = run?.takeIf { it.trace == null } ?: return
        val now = before.copy(seconds = ((elapsed() - began) / 1000).toInt(), at = now())
        val stayed = now.onScreen && now.home != null && now.seconds - now.home > OPENING
        val after = to(if (stayed) now.copy(closings = 0) else now)
        hasShown = hasShown || after.onScreen
        run = after
    }

    /**
     * A run that showed nothing, which Android starts for work of its own, leaves the file as it is: the next one that a person
     * sees has still to hear of the last that they saw.
     */
    fun save() {
        synchronized(writing) {
            val run = worthSaving() ?: return
            try {
                folder.mkdirs()
                file.writeWhole(textOf(run))
            } catch (_: IOException) {
                // A full disk: the next start knows nothing of this run.
            }
        }
    }

    @Synchronized
    private fun worthSaving() = run?.takeIf { hasShown || it.trace != null }
}

/** Whole or not at all: the TV may be unplugged at any time, and its disk full. */
internal fun File.writeWhole(text: String) {
    val new = File(parentFile, "$name.new")
    try {
        new.writeText(text)
        Files.move(new.toPath(), toPath(), StandardCopyOption.REPLACE_EXISTING)
    } finally {
        new.delete()
    }
}

private const val FORM = "1"
private const val END = "end"

/** The form, and a line for each thing that is said of a run. */
private const val LINES = 11

private fun textOf(run: LastRun) = buildList {
    add(FORM)
    add(run.pid)
    add(run.version)
    add(run.boot)
    add(run.screen.orEmpty())
    add(run.seconds)
    add(run.freeMb)
    add(run.at)
    add(run.onScreen)
    add(run.home ?: "")
    add(run.closings)
    addAll(run.trace?.lines.orEmpty())
    add(END)
}.joinToString("\n")

private fun read(text: String): LastRun? {
    val lines = text.split('\n')
    if (lines.first() != FORM || lines.last() != END) return null
    val (pid, version, boot, screen, seconds) = lines.drop(1)
    val (free, at, onScreen, home, closings) = lines.drop(6)
    return LastRun(
        pid.toInt(), version, boot.toInt(), screen.ifEmpty { null }, seconds.toInt(), free.toInt(), at.toLong(), onScreen.toBooleanStrict(),
        home.ifEmpty { null }?.toInt(), closings.toInt(), lines.subList(LINES, lines.lastIndex).takeIf { it.isNotEmpty() }?.let(::Trace),
    )
}
