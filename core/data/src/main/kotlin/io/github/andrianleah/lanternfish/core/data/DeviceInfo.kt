package io.github.andrianleah.lanternfish.core.data

import java.time.LocalDate

/** What About shows, as values: the screen turns them into text in the language shown. */
data class AboutInfo(
    val versionName: String,
    val updated: LocalDate,
    val model: String,
    val androidVersion: String,
    val freeBytes: Long,
    val totalBytes: Long,
    val installedApps: Int,
)

/** The launcher and the device, for About. */
interface DeviceInfo {
    /** The launcher's version, the device and its storage, with [installedApps] as given. */
    suspend fun read(installedApps: Int): AboutInfo
}
