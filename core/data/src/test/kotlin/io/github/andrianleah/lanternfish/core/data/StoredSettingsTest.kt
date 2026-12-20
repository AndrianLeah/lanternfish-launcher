package io.github.andrianleah.lanternfish.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.testing.InMemoryPreferences
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import org.junit.Assert.assertSame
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

    /** A store whose file is still being read: it emits only what the test sends it. */
    private class Unread : DataStore<Preferences> {
        override val data = MutableSharedFlow<Preferences>()
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = emptyPreferences()
    }

    /** The resolution chosen last, as a preferences file keeps it between starts. */
    private class Remembered(var resolution: RenderResolution? = null) : LastResolution {
        override fun read() = resolution
        override fun write(resolution: RenderResolution) {
            this.resolution = resolution
        }
    }

    @Test
    fun keepsTheDefaultsOnBlackUntilTheStoreHasEmitted() = runTest {
        val never = Unread()
        val data = never.data
        val stored = StoredSettings(SettingsStore(never), backgroundScope)
        runCurrent()
        assertEquals(LauncherSettings(background = Background.BLACK), stored.settings.value)
        val prefs = InMemoryPreferences()
        SettingsStore(prefs).update { it.copy(background = Background.NEBULA) }
        data.emit(prefs.data.value)
        runCurrent()
        assertEquals(Background.NEBULA, stored.settings.value.background)
    }

    /** Android closed the launcher, and it starts again: its first frame is drawn at the resolution chosen last. */
    @Test
    fun untilTheStoreHasEmittedTheResolutionIsTheOneChosenLast() = runTest {
        val stored = StoredSettings(SettingsStore(Unread()), backgroundScope, Remembered(RenderResolution.FHD))
        runCurrent()
        assertEquals(LauncherSettings(background = Background.BLACK, renderResolution = RenderResolution.FHD), stored.settings.value)
    }

    @Test
    fun theStoredResolutionIsRememberedForTheNextStart() = runTest {
        val remembered = Remembered()
        val store = inMemorySettingsStore(LauncherSettings(renderResolution = RenderResolution.QHD))
        StoredSettings(store, backgroundScope, remembered)
        runCurrent()
        assertEquals(RenderResolution.QHD, remembered.resolution)
        store.update { it.copy(renderResolution = RenderResolution.FHD) }
        runCurrent()
        assertEquals(RenderResolution.FHD, remembered.resolution)
    }

    /**
     * DataStore reads its file in the coroutine that first collects it: read there, on the main thread, a test blocking
     * that thread for a write waited for a read that waited for the thread.
     */
    @Test
    fun theStoreIsReadOnTheDispatcherForInputAndOutput() = runTest {
        var readOn: CoroutineContext.Element? = null
        val reading = object : DataStore<Preferences> {
            override val data = flow {
                readOn = currentCoroutineContext()[ContinuationInterceptor]
                emit(emptyPreferences())
            }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = emptyPreferences()
        }
        val io = StandardTestDispatcher(testScheduler, name = "io")
        StoredSettings(SettingsStore(reading), backgroundScope, io = io)
        runCurrent()
        assertSame(io, readOn)
    }
}
