package io.github.andrianleah.lanternfish.core.update

/** Where the launcher's own update stands. */
sealed interface UpdateState {
    data object NotChecked : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object CheckFailed : UpdateState
    data class Available(override val release: Release) : UpdateState
    data class Downloading(override val release: Release, val bytes: Long, val total: Long) : UpdateState
    data class DownloadFailed(override val release: Release) : UpdateState
    data class NeedsPermission(override val release: Release) : UpdateState
    data class Installing(override val release: Release) : UpdateState
    data class InstallFailed(override val release: Release) : UpdateState

    /** The newer version that is out and not installed yet; null when there is none. */
    val release: Release? get() = null
}
