package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.data.DeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

/** [DeviceInfo] that answers [about] with the app count it is asked for, and records each count. */
class FakeDeviceInfo(about: AboutInfo = AboutInfo("version", LocalDate.of(2026, 12, 1), "device", "11", 0, 0, 0)) : DeviceInfo {
    val about = MutableStateFlow(about)

    /** The app count of every [read], in order. */
    val reads = mutableListOf<Int>()

    override suspend fun read(installedApps: Int): AboutInfo {
        reads += installedApps
        return about.value.copy(installedApps = installedApps)
    }
}
