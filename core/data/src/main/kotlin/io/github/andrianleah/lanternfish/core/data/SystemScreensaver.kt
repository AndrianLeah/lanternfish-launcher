package io.github.andrianleah.lanternfish.core.data

/** The system's "start the screensaver after" delay. Every call goes through Binder: call them off the main thread. */
interface SystemScreensaver {
    /** Whether the launcher may write the delay (WRITE_SETTINGS). */
    fun canWrite(): Boolean

    /** The delay in ms, or null when the system has none stored. */
    fun startDelayMs(): Long?

    /** Stores [ms]; false without the permission. */
    fun setStartDelayMs(ms: Long): Boolean
}
