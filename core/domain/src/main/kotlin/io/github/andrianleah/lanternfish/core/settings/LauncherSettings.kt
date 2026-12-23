package io.github.andrianleah.lanternfish.core.settings

import io.github.andrianleah.lanternfish.core.apps.HomeList

data class LauncherSettings(
    val homeApps: List<String> = emptyList(),
    val showLastUsed: Boolean = true,
    val homeStyle: HomeStyle = HomeStyle.STAGE,
    /** The tiles of the board whose size the user chose, by package; the others have a size by their place. */
    val tileSizes: Map<String, TileSize> = emptyMap(),
    val clock: ClockFormat = ClockFormat.AUTO,
    val allAppsOrder: AllAppsOrder = AllAppsOrder.ALPHABETICAL,
    val showSystemApps: Boolean = false,
    val background: Background = Background.MOSAIC,
    val intensity: Intensity = Intensity.LOW,
    val tintFromApp: Boolean = true,
    /** The folder of the PHOTO background, as MediaStore writes it: a path that ends in a slash. Empty until one is chosen. */
    val backgroundFolder: String = "",
    /** How long each photo stays behind the home: one of [BACKGROUND_PHOTO_MINUTES], or [ONE_PHOTO]. */
    val backgroundPhotoMinutes: Int = 60,
    /** The file name of the photo to keep with [ONE_PHOTO]; the folder's first when it isn't there. */
    val backgroundPhoto: String = "",
    /** The icon pack's package; [NO_ICON_PACK] for none. */
    val iconPack: String = DEFAULT_ICON_PACK,
    val missingIcon: MissingIcon = MissingIcon.MONOGRAM,
    /** The screensaver's folder, written like [backgroundFolder]. */
    val photoFolder: String = "",
    val screensaverStyle: ScreensaverStyle = ScreensaverStyle.OPENING,
    val photoSeconds: Int = 20,
    val photoOrder: PhotoOrder = PhotoOrder.RANDOM,
    val portraits: PortraitMode = PortraitMode.PAIR,
    val captions: Boolean = true,
    val nightClockOnly: Boolean = true,
    /** Whether the launcher looks for updates by itself, once a day. */
    val checkUpdates: Boolean = true,
    /** How many lines of the display the launcher draws at most; the display's own when it has fewer. */
    val renderResolution: RenderResolution = RenderResolution.UHD,
) {
    /** The icon pack to use, or null for none. */
    val chosenIconPack: String? get() = iconPack.ifEmpty { null }

    /** What is behind the home: the chosen [background] with BLOCKS, and nothing with the styles that fill the screen. */
    val homeBackground: Background get() = if (homeStyle == HomeStyle.BLOCKS) background else Background.BLACK

    /** Without [pkg] on the home, and without what was chosen for it there. */
    fun withoutHomeApp(pkg: String): LauncherSettings =
        copy(homeApps = HomeList.remove(homeApps, pkg), tileSizes = tileSizes - pkg)

    companion object {
        /** Lanternfish Icon Pack: the launcher's own icons, in their own app. */
        const val DEFAULT_ICON_PACK = "io.github.andrianleah.lanternfish.iconpack"

        /** "None": stored as its own value, since a missing value means [DEFAULT_ICON_PACK]. */
        const val NO_ICON_PACK = ""
    }
}
