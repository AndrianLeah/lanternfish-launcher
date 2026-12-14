package io.github.andrianleah.lanternfish.core.testing

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Preferences kept in memory: writes apply one at a time, in order, like a file's DataStore. */
class InMemoryPreferences(initial: Preferences = emptyPreferences()) : DataStore<Preferences> {
    private val state = MutableStateFlow(initial)
    private val lock = Mutex()

    override val data: StateFlow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        lock.withLock {
            // Frozen: the editor's mutable copy must not change what was stored.
            transform(state.value).toPreferences().also { state.value = it }
        }
}

/** A [SettingsStore] kept in memory, holding [initial] to start with. */
fun inMemorySettingsStore(initial: LauncherSettings = LauncherSettings()): SettingsStore {
    val store = SettingsStore(InMemoryPreferences())
    if (initial != LauncherSettings()) runBlocking { store.update { initial } }
    return store
}
