package io.github.andrianleah.lanternfish.core.report

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import java.io.File
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Keeps [notes] as the launcher comes, shows its screens and goes, with the memory that is free on the TV. That is asked for and
 * written down in the [background], one thing after another: on the main thread a screen may be moving. A screen that stays has
 * to be one that [answers], or a home that hangs as it opens would be taken for one that opened well.
 */
class RunWatch(
    internal val notes: RunNotes,
    private val freeMb: () -> Int,
    private val answers: suspend () -> Unit,
    private val background: CoroutineScope,
) : ScreenWatch {
    /** How many activities show. */
    private var showing = 0

    /** The launcher's own screen, which the screensaver may be over. */
    private var screen: Pair<String, Boolean>? = null
    private var hasScreensaver = false
    private var asking: Job? = null

    fun follow(app: Application) {
        app.registerActivityLifecycleCallbacks(Comings())
        app.registerComponentCallbacks(Shortages())
    }

    override fun screen(name: String, home: Boolean) {
        screen = name to home
        if (hasScreensaver) return
        notes.screen(name, home)
        keep()
        if (asking != null) askOnAndOn()
    }

    override fun screensaver(style: String?) {
        hasScreensaver = style != null
        if (style != null) {
            notes.screen("Screensaver, $style")
            keep()
            askOnAndOn()
        } else {
            screen?.let { (name, home) -> notes.screen(name, home) }
            keep()
            wentIfLast()
        }
    }

    private fun keep() = background.launch { keepNow() }

    private fun keepNow() {
        notes.memory(freeMb())
        notes.save()
    }

    /** From now: a home that stays is written down as soon as it has, or a TV unplugged meanwhile would call it one that closed. */
    private fun askOnAndOn() {
        asking?.cancel()
        asking = background.launch {
            while (isActive) {
                delay(BETWEEN)
                answers()
                keepNow()
            }
        }
    }

    private fun wentIfLast() {
        if (showing > 0 || hasScreensaver) return
        asking?.cancel()
        asking = null
        notes.left()
        keep()
    }

    private inner class Comings : Application.ActivityLifecycleCallbacks {
        // From here on it can fail before anybody sees it.
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            notes.shown()
            keep()
        }

        override fun onActivityStarted(activity: Activity) {
            showing++
            notes.shown()
            keep()
            askOnAndOn()
        }

        override fun onActivityStopped(activity: Activity) {
            showing--
            wentIfLast()
        }

        // One that closed before it showed never stopped.
        override fun onActivityDestroyed(activity: Activity) = wentIfLast()

        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    }

    private inner class Shortages : ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            keep()
        }

        override fun onConfigurationChanged(newConfig: Configuration) = Unit

        @Deprecated("Android asks for it, and says the same in onTrimMemory")
        override fun onLowMemory() = Unit
    }

    private companion object {
        val BETWEEN = (OPENING + 1).seconds
    }
}

/**
 * Reads how the last run went, and has this one written down for the next, its errors too. To be called before anything else
 * of [app], with the [version] that runs.
 */
fun watchRun(app: Application, version: String): RunWatch {
    val notes = RunNotes(reportFolder(app), System::currentTimeMillis, SystemClock::elapsedRealtime)
    notes.begin(Process.myPid(), version, bootOf(app))
    val freeMb = { memoryOf(app).availMem.inMb() }
    Catcher(notes, freeMb).install()
    return RunWatch(notes, freeMb, { mainThreadOf(app) }, CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))).also { it.follow(app) }
}

/** Returns once the main thread has had time for something new. */
private suspend fun mainThreadOf(context: Context) =
    suspendCancellableCoroutine { answer -> context.mainExecutor.execute { answer.resume(Unit) } }

/** What the launcher keeps of how it ran: it stays on this TV. */
internal fun reportFolder(context: Context) = File(context.noBackupFilesDir, "report")

/** How many times the TV has started. */
internal fun bootOf(context: Context) = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

/** The TV's memory, not this app's share of it. */
internal fun memoryOf(context: Context) =
    ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }

internal fun Long.inMb() = (this shr 20).toInt()
