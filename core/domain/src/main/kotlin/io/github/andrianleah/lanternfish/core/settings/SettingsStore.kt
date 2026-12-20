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
        val homeStyle = stringPreferencesKey("home_style")
        val tileSizes = stringPreferencesKey("tile_sizes")
        val clock = stringPreferencesKey("clock")
        val allAppsOrder = stringPreferencesKey("all_apps_order")
        val showSystemApps = booleanPreferencesKey("show_system_apps")
        val background = stringPreferencesKey("background")
        val intensity = stringPreferencesKey("intensity")
        val tintFromApp = booleanPreferencesKey("tint_from_app")
        val backgroundFolder = stringPreferencesKey("background_folder")
        val backgroundPhotoMinutes = intPreferencesKey("background_photo_minutes")
        val backgroundPhoto = stringPreferencesKey("background_photo")
        val iconPack = stringPreferencesKey("icon_pack")
        val missingIcon = stringPreferencesKey("missing_icon")
        val photoFolder = stringPreferencesKey("photo_folder")
        val screensaverStyle = stringPreferencesKey("screensaver_style")
        val photoSeconds = intPreferencesKey("photo_seconds")
        val photoOrder = stringPreferencesKey("photo_order")
        val portraits = stringPreferencesKey("portraits")
        val captions = booleanPreferencesKey("captions")
        val nightClockOnly = booleanPreferencesKey("night_clock_only")
        val checkUpdates = booleanPreferencesKey("check_updates")
        val renderResolution = stringPreferencesKey("render_resolution")

        /** The removed "Stile" choice: still read, and dropped on the next write. */
        val legacyIconStyle = stringPreferencesKey("icon_style")

        /** The row and the grid the home had up to 0.2.0: dropped on the next write. */
        val legacyHomeLayout = stringPreferencesKey("home_layout")
        val legacyGridColumns = intPreferencesKey("grid_columns")
    }

    private fun Preferences.toSettings(): LauncherSettings {
        val d = LauncherSettings()
        // "App icons" now means no pack, with the apps' own icons as the fallback.
        val legacyAppIcons = this[Keys.legacyIconStyle] == LEGACY_APP_ICONS
        return LauncherSettings(
            homeApps = HomeList.decode(this[Keys.homeApps]),
            showLastUsed = this[Keys.showLastUsed] ?: d.showLastUsed,
            homeStyle = enumOr(this[Keys.homeStyle], d.homeStyle),
            tileSizes = decodeSizes(this[Keys.tileSizes]),
            clock = enumOr(this[Keys.clock], d.clock),
            allAppsOrder = enumOr(this[Keys.allAppsOrder], d.allAppsOrder),
            showSystemApps = this[Keys.showSystemApps] ?: d.showSystemApps,
            background = enumOr(this[Keys.background], d.background),
            intensity = enumOr(this[Keys.intensity], d.intensity),
            tintFromApp = this[Keys.tintFromApp] ?: d.tintFromApp,
            backgroundFolder = this[Keys.backgroundFolder] ?: d.backgroundFolder,
            backgroundPhotoMinutes = this[Keys.backgroundPhotoMinutes]
                ?.takeIf { it == ONE_PHOTO || it in BACKGROUND_PHOTO_MINUTES } ?: d.backgroundPhotoMinutes,
            backgroundPhoto = this[Keys.backgroundPhoto] ?: d.backgroundPhoto,
            iconPack = if (legacyAppIcons) LauncherSettings.NO_ICON_PACK else this[Keys.iconPack] ?: d.iconPack,
            missingIcon = if (legacyAppIcons) MissingIcon.APP_ICON else enumOr(this[Keys.missingIcon], d.missingIcon),
            photoFolder = this[Keys.photoFolder] ?: d.photoFolder,
            screensaverStyle = enumOr(this[Keys.screensaverStyle], d.screensaverStyle),
            photoSeconds = this[Keys.photoSeconds]?.takeIf { it in PHOTO_SECONDS } ?: d.photoSeconds,
            photoOrder = enumOr(this[Keys.photoOrder], d.photoOrder),
            portraits = enumOr(this[Keys.portraits], d.portraits),
            captions = this[Keys.captions] ?: d.captions,
            nightClockOnly = this[Keys.nightClockOnly] ?: d.nightClockOnly,
            checkUpdates = this[Keys.checkUpdates] ?: d.checkUpdates,
            renderResolution = enumOr(this[Keys.renderResolution], d.renderResolution),
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.write(s: LauncherSettings) {
        this[Keys.homeApps] = HomeList.encode(s.homeApps)
        this[Keys.showLastUsed] = s.showLastUsed
        this[Keys.homeStyle] = s.homeStyle.name
        this[Keys.tileSizes] = s.tileSizes.entries.joinToString("\n") { (app, size) -> "$app=${size.name}" }
        remove(Keys.legacyHomeLayout)
        remove(Keys.legacyGridColumns)
        this[Keys.clock] = s.clock.name
        this[Keys.allAppsOrder] = s.allAppsOrder.name
        this[Keys.showSystemApps] = s.showSystemApps
        this[Keys.background] = s.background.name
        this[Keys.intensity] = s.intensity.name
        this[Keys.tintFromApp] = s.tintFromApp
        this[Keys.backgroundFolder] = s.backgroundFolder
        this[Keys.backgroundPhotoMinutes] = s.backgroundPhotoMinutes
        this[Keys.backgroundPhoto] = s.backgroundPhoto
        this[Keys.iconPack] = s.iconPack
        remove(Keys.legacyIconStyle)
        this[Keys.missingIcon] = s.missingIcon.name
        this[Keys.photoFolder] = s.photoFolder
        this[Keys.screensaverStyle] = s.screensaverStyle.name
        this[Keys.photoSeconds] = s.photoSeconds
        this[Keys.photoOrder] = s.photoOrder.name
        this[Keys.portraits] = s.portraits.name
        this[Keys.captions] = s.captions
        this[Keys.nightClockOnly] = s.nightClockOnly
        this[Keys.checkUpdates] = s.checkUpdates
        this[Keys.renderResolution] = s.renderResolution.name
    }

    private fun decodeSizes(stored: String?): Map<String, TileSize> = stored.orEmpty().lines().mapNotNull { line ->
        val size = TileSize.entries.firstOrNull { it.name == line.substringAfter('=', "") } ?: return@mapNotNull null
        line.substringBefore('=') to size
    }.toMap()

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
