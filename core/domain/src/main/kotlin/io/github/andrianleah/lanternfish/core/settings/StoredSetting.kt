package io.github.andrianleah.lanternfish.core.settings

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.andrianleah.lanternfish.core.apps.HomeList

/**
 * One of [LauncherSettings]' values in the preferences file: the [key] it is under, how it is written, and how it is
 * read back. A value that is missing, or that [decode] does not know, as a later version may have written, leaves the
 * default.
 */
internal class StoredSetting<T, S : Any>(
    private val key: Preferences.Key<S>,
    private val get: (LauncherSettings) -> T,
    private val encode: (T) -> S,
    private val decode: (S) -> T?,
    private val set: LauncherSettings.(T & Any) -> LauncherSettings,
) {
    fun read(from: Preferences, into: LauncherSettings): LauncherSettings =
        from[key]?.let(decode)?.let { into.set(it) } ?: into

    fun write(settings: LauncherSettings, to: MutablePreferences) {
        to[key] = encode(get(settings))
    }
}

/** Every setting, one entry each: a new one is a value of [LauncherSettings] and a line here. */
internal val STORED_SETTINGS: List<StoredSetting<*, *>> = listOf(
    StoredSetting(stringPreferencesKey("home_apps"), LauncherSettings::homeApps, HomeList::encode, HomeList::decode) { copy(homeApps = it) },
    flag("show_last_used", LauncherSettings::showLastUsed) { copy(showLastUsed = it) },
    choice("home_style", LauncherSettings::homeStyle) { copy(homeStyle = it) },
    StoredSetting(stringPreferencesKey("tile_sizes"), LauncherSettings::tileSizes, ::encodeSizes, ::decodeSizes) { copy(tileSizes = it) },
    choice("clock", LauncherSettings::clock) { copy(clock = it) },
    choice("all_apps_order", LauncherSettings::allAppsOrder) { copy(allAppsOrder = it) },
    flag("show_system_apps", LauncherSettings::showSystemApps) { copy(showSystemApps = it) },
    choice("background", LauncherSettings::background) { copy(background = it) },
    choice("intensity", LauncherSettings::intensity) { copy(intensity = it) },
    flag("tint_from_app", LauncherSettings::tintFromApp) { copy(tintFromApp = it) },
    text("background_folder", LauncherSettings::backgroundFolder) { copy(backgroundFolder = it) },
    number("background_photo_minutes", LauncherSettings::backgroundPhotoMinutes, BACKGROUND_PHOTO_MINUTES + ONE_PHOTO) {
        copy(backgroundPhotoMinutes = it)
    },
    text("background_photo", LauncherSettings::backgroundPhoto) { copy(backgroundPhoto = it) },
    text("icon_pack", LauncherSettings::iconPack) { copy(iconPack = it) },
    choice("missing_icon", LauncherSettings::missingIcon) { copy(missingIcon = it) },
    text("photo_folder", LauncherSettings::photoFolder) { copy(photoFolder = it) },
    choice("screensaver_style", LauncherSettings::screensaverStyle) { copy(screensaverStyle = it) },
    number("photo_seconds", LauncherSettings::photoSeconds, PHOTO_SECONDS) { copy(photoSeconds = it) },
    choice("photo_order", LauncherSettings::photoOrder) { copy(photoOrder = it) },
    choice("portraits", LauncherSettings::portraits) { copy(portraits = it) },
    flag("captions", LauncherSettings::captions) { copy(captions = it) },
    flag("night_clock_only", LauncherSettings::nightClockOnly) { copy(nightClockOnly = it) },
    flag("check_updates", LauncherSettings::checkUpdates) { copy(checkUpdates = it) },
    choice("render_resolution", LauncherSettings::renderResolution) { copy(renderResolution = it) },
)

private fun flag(name: String, get: (LauncherSettings) -> Boolean, set: LauncherSettings.(Boolean) -> LauncherSettings) =
    StoredSetting(booleanPreferencesKey(name), get, { it }, { it }, set)

private fun text(name: String, get: (LauncherSettings) -> String, set: LauncherSettings.(String) -> LauncherSettings) =
    StoredSetting(stringPreferencesKey(name), get, { it }, { it }, set)

/** One of the [offered] numbers. */
private fun number(
    name: String,
    get: (LauncherSettings) -> Int,
    offered: Collection<Int>,
    set: LauncherSettings.(Int) -> LauncherSettings,
) = StoredSetting(intPreferencesKey(name), get, { it }, { stored -> stored.takeIf { it in offered } }, set)

/** One of an enum's values, stored by name: the order they are declared in may change, their names may not. */
private inline fun <reified E : Enum<E>> choice(
    name: String,
    noinline get: (LauncherSettings) -> E,
    noinline set: LauncherSettings.(E) -> LauncherSettings,
) = StoredSetting(stringPreferencesKey(name), get, { it.name }, { stored -> enumValues<E>().firstOrNull { it.name == stored } }, set)

/** A line for each app: its package, an equals sign, its size. A line that is anything else is left out. */
private fun encodeSizes(sizes: Map<String, TileSize>): String =
    sizes.entries.joinToString("\n") { (app, size) -> "$app=${size.name}" }

private fun decodeSizes(stored: String): Map<String, TileSize> = stored.lines().mapNotNull { line ->
    val size = TileSize.entries.firstOrNull { it.name == line.substringAfter('=', "") } ?: return@mapNotNull null
    line.substringBefore('=') to size
}.toMap()
