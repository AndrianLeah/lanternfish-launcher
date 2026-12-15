package io.github.andrianleah.lanternfish.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.andrianleah.lanternfish.core.apps.HomeList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException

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
     * The stored settings. After a read error the file is read again, 1, 2, 4… up to 30 s later, until it works;
     * meanwhile the collector has the defaults, if it had nothing yet, so the launcher never waits for them.
     */
    val settings: Flow<LauncherSettings> = flow {
        var emitted = false
        emitAll(
            dataStore.data
                .onEach { emitted = true }
                .retryWhen { e, attempt ->
                    if (e !is IOException) return@retryWhen false
                    onError(e)
                    if (!emitted) {
                        emitted = true
                        emit(emptyPreferences())
                    }
                    delay(retryDelayMs(attempt))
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

    private object Keys {
        val homeApps = stringPreferencesKey("home_apps")
        val showLastUsed = booleanPreferencesKey("show_last_used")
        val homeLayout = stringPreferencesKey("home_layout")
        val gridColumns = intPreferencesKey("grid_columns")
        val clock = stringPreferencesKey("clock")
        val allAppsOrder = stringPreferencesKey("all_apps_order")
        val showSystemApps = booleanPreferencesKey("show_system_apps")
        val background = stringPreferencesKey("background")
        val intensity = stringPreferencesKey("intensity")
        val tintFromApp = booleanPreferencesKey("tint_from_app")
        val iconPack = stringPreferencesKey("icon_pack")
        val missingIcon = stringPreferencesKey("missing_icon")
        val photoSeconds = intPreferencesKey("photo_seconds")
        val photoOrder = stringPreferencesKey("photo_order")
        val portraits = stringPreferencesKey("portraits")
        val captions = booleanPreferencesKey("captions")
        val nightClockOnly = booleanPreferencesKey("night_clock_only")
        val checkUpdates = booleanPreferencesKey("check_updates")

        /** The removed "Stile" choice: still read, and dropped on the next write. */
        val legacyIconStyle = stringPreferencesKey("icon_style")
    }

    private fun Preferences.toSettings(): LauncherSettings {
        val d = LauncherSettings()
        // "App icons" now means no pack, with the apps' own icons as the fallback.
        val legacyAppIcons = this[Keys.legacyIconStyle] == LEGACY_APP_ICONS
        return LauncherSettings(
            homeApps = HomeList.decode(this[Keys.homeApps]),
            showLastUsed = this[Keys.showLastUsed] ?: d.showLastUsed,
            homeLayout = enumOr(this[Keys.homeLayout], d.homeLayout),
            gridColumns = this[Keys.gridColumns]?.takeIf { it in GRID_COLUMNS } ?: d.gridColumns,
            clock = enumOr(this[Keys.clock], d.clock),
            allAppsOrder = enumOr(this[Keys.allAppsOrder], d.allAppsOrder),
            showSystemApps = this[Keys.showSystemApps] ?: d.showSystemApps,
            background = enumOr(this[Keys.background], d.background),
            intensity = enumOr(this[Keys.intensity], d.intensity),
            tintFromApp = this[Keys.tintFromApp] ?: d.tintFromApp,
            iconPack = if (legacyAppIcons) LauncherSettings.NO_ICON_PACK else this[Keys.iconPack] ?: d.iconPack,
            missingIcon = if (legacyAppIcons) MissingIcon.APP_ICON else enumOr(this[Keys.missingIcon], d.missingIcon),
            photoSeconds = this[Keys.photoSeconds]?.takeIf { it in PHOTO_SECONDS } ?: d.photoSeconds,
            photoOrder = enumOr(this[Keys.photoOrder], d.photoOrder),
            portraits = enumOr(this[Keys.portraits], d.portraits),
            captions = this[Keys.captions] ?: d.captions,
            nightClockOnly = this[Keys.nightClockOnly] ?: d.nightClockOnly,
            checkUpdates = this[Keys.checkUpdates] ?: d.checkUpdates,
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.write(s: LauncherSettings) {
        this[Keys.homeApps] = HomeList.encode(s.homeApps)
        this[Keys.showLastUsed] = s.showLastUsed
        this[Keys.homeLayout] = s.homeLayout.name
        this[Keys.gridColumns] = s.gridColumns.coerceIn(GRID_COLUMNS)
        this[Keys.clock] = s.clock.name
        this[Keys.allAppsOrder] = s.allAppsOrder.name
        this[Keys.showSystemApps] = s.showSystemApps
        this[Keys.background] = s.background.name
        this[Keys.intensity] = s.intensity.name
        this[Keys.tintFromApp] = s.tintFromApp
        this[Keys.iconPack] = s.iconPack
        remove(Keys.legacyIconStyle)
        this[Keys.missingIcon] = s.missingIcon.name
        this[Keys.photoSeconds] = s.photoSeconds
        this[Keys.photoOrder] = s.photoOrder.name
        this[Keys.portraits] = s.portraits.name
        this[Keys.captions] = s.captions
        this[Keys.nightClockOnly] = s.nightClockOnly
        this[Keys.checkUpdates] = s.checkUpdates
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    private companion object {
        const val FIRST_RETRY_MS = 1_000L
        const val MAX_RETRY_MS = 30_000L
        const val LEGACY_APP_ICONS = "APP_ICONS"

        /** 1 s after the first failure, doubling each time, never more than 30 s. */
        fun retryDelayMs(attempt: Long): Long =
            (FIRST_RETRY_MS shl attempt.coerceAtMost(5).toInt()).coerceAtMost(MAX_RETRY_MS)
    }
}
