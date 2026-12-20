package io.github.andrianleah.lanternfish.feature.home

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Whether this start of the launcher plays the start's motion. Asked once, as the home's view model is made. */
fun interface StartGate {
    fun take(): Boolean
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
    override fun take(): Boolean {
        val boot = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
        } catch (_: Settings.SettingNotFoundException) {
            null
        }
        val prefs = context.getSharedPreferences(StartRule.PREFERENCES, Context.MODE_PRIVATE)
        val played = if (prefs.contains(StartRule.PLAYED_BOOT)) prefs.getInt(StartRule.PLAYED_BOOT, 0) else null
        val plays = StartRule.playsMotion(boot, played, SystemClock.elapsedRealtime())
        if (plays && boot != null) prefs.edit().putInt(StartRule.PLAYED_BOOT, boot).apply()
        return plays
    }
}
