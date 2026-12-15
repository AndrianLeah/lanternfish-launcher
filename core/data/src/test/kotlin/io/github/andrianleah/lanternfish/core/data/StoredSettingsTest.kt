package io.github.andrianleah.lanternfish.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.testing.InMemoryPreferences
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The hot copy of the settings, which screens read from their first frame. */
@OptIn(ExperimentalCoroutinesApi::class)
class StoredSettingsTest {
    @Test
    fun reflectsTheStoredSettingsOnceLoaded() = runTest {
        val store = inMemorySettingsStore(LauncherSettings(background = Background.AURORA))
        val stored = StoredSettings(store, backgroundScope)
        runCurrent()
        assertEquals(Background.AURORA, stored.settings.value.background)
    }

    @Test
    fun followsLaterUpdatesWithNobodyCollecting() = runTest {
        val store = inMemorySettingsStore()
        val stored = StoredSettings(store, backgroundScope)
        runCurrent()
        assertEquals(LauncherSettings(), stored.settings.value)
        store.update { it.copy(background = Background.MATRIX) }
        runCurrent()
        assertEquals(Background.MATRIX, stored.settings.value.background)
    }

    @Test
    fun keepsTheDefaultsOnBlackUntilTheStoreHasEmitted() = runTest {
        val data = MutableSharedFlow<Preferences>()
        val never = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = data
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = emptyPreferences()
        }
        val stored = StoredSettings(SettingsStore(never), backgroundScope)
        runCurrent()
        assertEquals(LauncherSettings(background = Background.BLACK), stored.settings.value)
        val prefs = InMemoryPreferences()
        SettingsStore(prefs).update { it.copy(background = Background.NEBULA) }
        data.emit(prefs.data.value)
        runCurrent()
        assertEquals(Background.NEBULA, stored.settings.value.background)
    }
}
