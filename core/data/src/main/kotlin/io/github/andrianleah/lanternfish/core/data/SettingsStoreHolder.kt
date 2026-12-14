package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.settings.SettingsStore

/**
 * Implemented by the launcher's Application: gives the components the system starts from the manifest, such as
 * [PackageRemovedReceiver], the process's one [SettingsStore], however the app builds it.
 */
interface SettingsStoreHolder {
    val settingsStore: SettingsStore
}
