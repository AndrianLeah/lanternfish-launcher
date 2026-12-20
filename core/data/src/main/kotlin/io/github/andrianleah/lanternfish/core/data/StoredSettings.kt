package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import io.github.andrianleah.lanternfish.core.data.di.IoDispatcher
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/** The launcher's settings as a value that is always there, for screens to draw from their first frame. */
interface CurrentSettings {
    /**
     * The stored settings; until the store has emitted for the first time, the defaults on black, at the resolution
     * chosen last.
     */
    val settings: StateFlow<LauncherSettings>
}

/**
 * [CurrentSettings] kept hot on the process's scope, from the moment the process starts it. The scope runs on the main
 * thread, so a start's first layout comes before the stored settings: [lastResolution] gives it the resolution chosen.
 * The store is read on [io]: DataStore reads its file in the coroutine that first collects it, and the main thread only
 * receives what the file holds.
 */
@Singleton
class StoredSettings @Inject constructor(
    store: SettingsStore,
    @ApplicationScope scope: CoroutineScope,
    private val lastResolution: LastResolution = LastResolution.None,
    @IoDispatcher io: CoroutineDispatcher? = null,
) : CurrentSettings {
    private var remembered: RenderResolution? = lastResolution.read()

    override val settings: StateFlow<LauncherSettings> = store.settings
        .let { if (io != null) it.flowOn(io) else it }
        .onEach { remember(it.renderResolution) }
        .stateIn(scope, SharingStarted.Eagerly, UNREAD.copy(renderResolution = remembered ?: UNREAD.renderResolution))

    private fun remember(resolution: RenderResolution) {
        if (resolution == remembered) return
        remembered = resolution
        lastResolution.write(resolution)
    }

    internal companion object {
        /** The defaults, on black: whoever chose Black must not see the default background for a moment at every start. */
        val UNREAD = LauncherSettings(background = Background.BLACK)
    }
}
