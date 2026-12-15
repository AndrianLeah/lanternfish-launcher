package io.github.andrianleah.lanternfish.core.data

/** What the launcher asks the system to open. */
interface AppActions {
    /** False when the app has no launch activity, or the system refuses to start it. */
    fun launch(pkg: String): Boolean

    /**
     * Opens a companion app, as its own launcher entry does: the leanback launch intent, else the plain one. False when
     * the package has neither, or the system refuses to start it.
     */
    fun launchPackage(pkg: String): Boolean

    fun openAppInfo(pkg: String)

    fun uninstall(pkg: String)

    fun openSystemSettings()

    /** Android's list of the apps that may see when others were used. */
    fun openUsageAccess()

    /** Android's own screensaver settings: which screensaver runs, and after how long. */
    fun openScreensaverSettings()

    /** Start now: the screensaver in the launcher's own activity, not the system dream. */
    fun startScreensaver()
}
