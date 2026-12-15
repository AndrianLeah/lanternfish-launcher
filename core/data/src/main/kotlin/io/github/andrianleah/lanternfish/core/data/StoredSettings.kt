package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.settings.Background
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
    /** The stored settings; until the store has emitted for the first time, the defaults on black. */
    val settings: StateFlow<LauncherSettings>
}

/** [CurrentSettings] kept hot on the process's scope, from the moment the process starts it. */
@Singleton
class StoredSettings @Inject constructor(
    store: SettingsStore,
    @ApplicationScope scope: CoroutineScope,
) : CurrentSettings {
    override val settings: StateFlow<LauncherSettings> =
        store.settings.stateIn(scope, SharingStarted.Eagerly, UNREAD)

    internal companion object {
        /** The defaults, on black: whoever chose Black must not see the default background for a moment at every start. */
        val UNREAD = LauncherSettings(background = Background.BLACK)
    }
}
