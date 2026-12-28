package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.foundation.background
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle

/** Test tags of the settings' parts. */
internal object SettingsTags {
    const val TITLE = "settings.title"
    const val DEVICE_SETTINGS = "settings.device_settings"
    const val LAST_USED = "settings.lastUsed"
    const val CLOCK = "settings.clock"
    const val RESOLUTION = "settings.resolution"
    const val ORDER = "settings.order"
    const val SYSTEM_APPS = "settings.systemApps"
    const val INTENSITY = "settings.intensity"
    const val TINT = "settings.tint"
    const val PHOTO_FOLDER = "settings.photoFolder"
    const val PHOTO_TIME = "settings.photoTime"
    const val OPEN_PACK = "settings.openPack"
    const val ICON_PACK = "settings.iconPack"
    const val MISSING_ICON = "settings.missingIcon"
    const val UPDATES = "settings.updates"
    const val UPDATES_AUTO = "settings.updatesAuto"
    const val UPDATE_STATUS = "settings.updateStatus"
    const val UPDATE_STEP = "settings.updateStep"
    const val REPORT = "settings.report"
    const val LICENSES = "settings.licenses"
    const val FOLDER = "settings.folder"
    const val START_DELAY = "settings.startDelay"
    const val PHOTO_SECONDS = "settings.photoSeconds"
    const val PHOTO_ORDER = "settings.photoOrder"
    const val PORTRAITS = "settings.portraits"
    const val CAPTIONS = "settings.captions"
    const val NIGHT_CLOCK = "settings.nightClock"
    const val START_NOW = "settings.startNow"
    fun section(section: SettingsSection) = "settings.section.${section.name}"
    fun homeStyle(style: HomeStyle) = "settings.home.${style.name}"
    fun saverStyle(style: ScreensaverStyle) = "settings.screensaver.${style.name}"
    fun background(background: Background) = "settings.background.${background.name}"
    fun photo(name: String) = "settings.photo.$name"
    fun option(label: String) = "settings.option.$label"
}
