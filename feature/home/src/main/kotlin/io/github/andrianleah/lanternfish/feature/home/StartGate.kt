package io.github.andrianleah.lanternfish.feature.home

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Whether this start of the launcher plays the start's motion. Asked once, as the home's view model is made. */
fun interface StartGate {
    fun take(): Boolean

    /** This boot's motion has had its turn: something else was shown before the home, which now opens at once. */
    fun passed() = Unit
}

/** The rule [BootStartGate] follows, on plain values. */
internal object StartRule {
    /**
     * The motion plays on a boot it has not played on yet: once per boot. Any other cold start, as after Android closed
     * the launcher, fades the name instead. Where the boot count cannot be read, it plays early in the boot only.
     */
    fun playsMotion(bootCount: Int?, lastPlayedBoot: Int?, uptimeMillis: Long): Boolean =
        if (bootCount != null) bootCount != lastPlayedBoot else uptimeMillis < HomeScreenTokens.START_UPTIME_LIMIT_MILLIS

    /** The launcher's own preferences for the start; not a setting, kept across updates. */
    const val PREFERENCES = "start"
    const val PLAYED_BOOT = "played_boot"
}

/** The device's boot count against the one the motion last played on, which it stores when it plays. */
internal class BootStartGate @Inject constructor(@ApplicationContext private val context: Context) : StartGate {
    private val prefs get() = context.getSharedPreferences(StartRule.PREFERENCES, Context.MODE_PRIVATE)

    private fun boot(): Int? = try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
    } catch (_: Settings.SettingNotFoundException) {
        null
    }

    override fun take(): Boolean {
        val boot = boot()
        val prefs = prefs
        val played = if (prefs.contains(StartRule.PLAYED_BOOT)) prefs.getInt(StartRule.PLAYED_BOOT, 0) else null
        val plays = StartRule.playsMotion(boot, played, SystemClock.elapsedRealtime())
        if (plays) passed()
        return plays
    }

    override fun passed() {
        boot()?.let { prefs.edit().putInt(StartRule.PLAYED_BOOT, it).apply() }
    }
}
