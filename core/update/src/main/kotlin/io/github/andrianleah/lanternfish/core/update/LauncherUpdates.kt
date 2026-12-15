package io.github.andrianleah.lanternfish.core.update

import kotlinx.coroutines.flow.StateFlow

/** The launcher's updates and the icon pack's, as the screens see them ([Updater] is the real one). */
interface LauncherUpdates {
    val state: StateFlow<UpdateState>

    /** The icon pack's newer version, when one is out; the pack installs it itself. */
    val packUpdate: StateFlow<Version?>

    /** The launcher is in front: a check when one is due, or a step back from the system's screens. */
    fun onResume()

    /** Another app is in front: Android's installer must not open over it. */
    fun onPause()

    /** Asks GitHub now; ignored while a download or an install runs. */
    fun check()

    /** Downloads the offered release and hands it to Android, or asks for "Install unknown apps" first. */
    fun install()

    /**
     * Whether this version is the update the user has just confirmed: Android then shows whatever was open before
     * the launcher, and the home should come back by itself. True once per update.
     */
    suspend fun justUpdated(): Boolean

    /** Opens the system screen where the launcher is allowed to install. */
    fun allowInstalls()
}
