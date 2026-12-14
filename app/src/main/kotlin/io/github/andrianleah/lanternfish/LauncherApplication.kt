package io.github.andrianleah.lanternfish

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.SettingsStoreHolder
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import javax.inject.Inject

@HiltAndroidApp
class LauncherApplication : Application(), SettingsStoreHolder {
    /** Hilt's one store for the process, injected in onCreate, before any receiver runs. */
    @Inject override lateinit var settingsStore: SettingsStore

    /** Injected here to start loading the settings with the process, long before any screen draws. */
    @Inject lateinit var currentSettings: CurrentSettings
}
