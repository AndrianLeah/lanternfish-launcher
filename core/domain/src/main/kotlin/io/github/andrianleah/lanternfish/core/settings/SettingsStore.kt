package io.github.andrianleah.lanternfish.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen

/**
 * The launcher's settings in [dataStore]. The launcher is the home screen, so a storage error must not crash it:
 * an [IOException] goes to [onError] instead. A failed read gives the defaults until a read works again; a failed
 * write changes nothing, and the stored settings stay as they were.
 */
class SettingsStore(
    private val dataStore: DataStore<Preferences>,
    private val onError: (IOException) -> Unit = {},
) {
    /**
     * The stored settings. After a read error the file is read again, 1, 2, 4… up to 30 s later, until it works, and
     * the next error starts from 1 s; meanwhile the collector has the defaults, if it had nothing yet, so the launcher
     * never waits for them.
     */
    val settings: Flow<LauncherSettings> = flow {
        var emitted = false
        var failures = 0
        emitAll(
            dataStore.data
                .onEach {
                    emitted = true
                    failures = 0
                }
                .retryWhen { e, _ ->
                    if (e !is IOException) return@retryWhen false
                    onError(e)
                    if (!emitted) {
                        emitted = true
                        emit(emptyPreferences())
                    }
                    delay(retryDelayMs(failures++))
                    true
                },
        )
    }.map { it.toSettings() }

    /** The stored settings, read once; null when the storage fails, where a default would be a guess. */
    suspend fun read(): LauncherSettings? = try {
        dataStore.data.first().toSettings()
    } catch (e: IOException) {
        onError(e)
        null
    }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        try {
            dataStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
        } catch (e: IOException) {
            onError(e)
        }
    }

    private fun Preferences.toSettings(): LauncherSettings {
        val stored = STORED_SETTINGS.fold(LauncherSettings()) { settings, setting -> setting.read(this, settings) }
        // "App icons" now means no pack, with the apps' own icons as the fallback.
        val appIcons = this[legacyIconStyle] == LEGACY_APP_ICONS
        return if (appIcons) stored.copy(iconPack = LauncherSettings.NO_ICON_PACK, missingIcon = MissingIcon.APP_ICON) else stored
    }

    private fun MutablePreferences.write(settings: LauncherSettings) {
        STORED_SETTINGS.forEach { it.write(settings, this) }
        LEGACY_KEYS.forEach { remove(it) }
    }

    private companion object {
        const val FIRST_RETRY_MS = 1_000L
        const val MAX_RETRY_MS = 30_000L

        /** The removed choice between a pack's icons and the apps' own: still read, and dropped on the next write. */
        val legacyIconStyle = stringPreferencesKey("icon_style")
        const val LEGACY_APP_ICONS = "APP_ICONS"

        /** What is dropped on the next write: that choice, and the row and the grid the home had up to 0.2.0. */
        val LEGACY_KEYS = listOf(legacyIconStyle, stringPreferencesKey("home_layout"), intPreferencesKey("grid_columns"))

        /** 1 s after the first failure in a row, doubling with those [before] it, never more than 30 s. */
        fun retryDelayMs(before: Int): Long =
            (FIRST_RETRY_MS shl before.coerceAtMost(5)).coerceAtMost(MAX_RETRY_MS)
    }
}
