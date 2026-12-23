package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import java.util.Locale

/** An installed icon pack. */
data class IconPack(val packageName: String, val label: String)

/** Icons and brand colours of the installed apps, and the installed icon packs. */
interface AppIcons {
    /**
     * [app]'s icon with the icon [settings], a monogram capitalised in [locale]; it may decode a bitmap, so call it
     * off the main thread.
     */
    fun source(app: AppEntry, settings: LauncherSettings, locale: Locale = Locale.getDefault()): IconSource

    /** The colour of [app]'s banner or icon; null when it has neither. */
    suspend fun brand(app: AppEntry): Argb?

    fun installedPacks(): List<IconPack>

    /** Drops what is kept for [pkg], after the system installed, updated or removed it. */
    suspend fun forget(pkg: String)
}
