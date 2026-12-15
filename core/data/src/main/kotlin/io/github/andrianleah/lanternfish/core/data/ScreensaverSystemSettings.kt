package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.provider.Settings
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * The system's "start the screensaver after" delay. Android TV's Screen saver → When to start
 * writes [Settings.System.SCREEN_OFF_TIMEOUT] in ms and nothing else (checked on the Android 11 TV
 * emulator). Writing needs WRITE_SETTINGS, which Android TV has no screen for, so without it the settings open Android's own: only `adb shell appops set
 * io.github.andrianleah.lanternfish WRITE_SETTINGS allow` grants it. Every call goes through Binder: call them off the
 * main thread.
 */
class ScreensaverSystemSettings @Inject constructor(@ApplicationContext context: Context) : SystemScreensaver {
    private val context = context.applicationContext

    override fun canWrite(): Boolean = Settings.System.canWrite(context)

    override fun startDelayMs(): Long? = Settings.System.getLong(context.contentResolver, KEY, -1L).takeIf { it >= 0 }

    /** Stores [ms], capped to an Int as the system reads it; false without the permission. */
    override fun setStartDelayMs(ms: Long): Boolean {
        if (!canWrite()) return false
        return try {
            Settings.System.putInt(context.contentResolver, KEY, ms.coerceIn(0, NEVER).toInt())
        } catch (e: SecurityException) {
            Log.w(TAG, "No permission to write the screensaver delay", e)
            false
        }
    }

    companion object {
        private const val KEY = Settings.System.SCREEN_OFF_TIMEOUT
        private const val TAG = "LauncherSaver"
        private const val MINUTE_MS = 60_000L

        /** "Mai": the largest value the system stores. */
        const val NEVER = Int.MAX_VALUE.toLong()
        const val HOUR_MS = 60 * MINUTE_MS

        /** The choices of Start after: 5, 10, 15 and 30 minutes, 1 hour, then Never. */
        val DELAYS: List<Long> = listOf(5, 10, 15, 30, 60).map { it * MINUTE_MS } + NEVER
    }
}
