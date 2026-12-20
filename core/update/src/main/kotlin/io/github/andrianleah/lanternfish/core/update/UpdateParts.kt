package io.github.andrianleah.lanternfish.core.update

import java.io.File
import kotlinx.coroutines.flow.Flow

/** A download's steps: progress, then the whole file, with the release's dex metadata when it came too, or a failure. */
sealed interface Download {
    data class Progress(val bytes: Long, val total: Long) : Download
    data class Done(val file: File, val dexMetadata: File? = null) : Download
    data class Failed(val bytes: Long, val total: Long) : Download
}

/** Downloads a release's APK ([ApkDownloader] is the real one). */
interface ReleaseDownloader {
    fun download(release: Release): Flow<Download>

    /** Deletes APKs, and their dex metadata, an earlier run left behind. */
    fun clean()
}

/** What happened when an APK was handed to Android. */
sealed interface InstallResult {
    data object Started : InstallResult
    data object NeedsPermission : InstallResult
    data class Failed(val reason: String) : InstallResult
}

/** Android's answers about an install session. */
sealed interface InstallEvent {
    /** It needs the user's OK: [ask] opens its screen, and is false when that fails. */
    class NeedsUser(val sessionId: Int, val ask: () -> Boolean) : InstallEvent

    /** It is over, with a `PackageInstaller.STATUS_*`. */
    data class Finished(val status: Int) : InstallEvent
}

/** Installs a downloaded APK ([UpdateInstaller] is the real one). */
interface ApkInstaller {
    /** What Android says about the sessions handed to it. */
    val events: Flow<InstallEvent>

    fun canInstall(): Boolean

    /** Hands [apk] to Android, with [dexMetadata], the profile it compiles the app with as it installs it, when there is one. */
    suspend fun install(apk: File, dexMetadata: File? = null): InstallResult

    /** Drops a session that waits for the user. */
    fun abandon(sessionId: Int)

    /** Opens the system screen where "Install unknown apps" is allowed for the launcher, or the nearest one there is. */
    fun openPermissionSettings()
}
