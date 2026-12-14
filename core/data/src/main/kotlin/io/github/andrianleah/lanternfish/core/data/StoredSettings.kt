package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/** The launcher's settings as a value that is always there, for screens to draw from their first frame. */
interface CurrentSettings {
    /** The stored settings; the defaults only until the store has emitted for the first time. */
    val settings: StateFlow<LauncherSettings>
}

/** [CurrentSettings] kept hot on the process's scope, from the moment the process starts it. */
@Singleton
class StoredSettings @Inject constructor(
    store: SettingsStore,
    @ApplicationScope scope: CoroutineScope,
) : CurrentSettings {
    override val settings: StateFlow<LauncherSettings> =
        store.settings.stateIn(scope, SharingStarted.Eagerly, LauncherSettings())
}
