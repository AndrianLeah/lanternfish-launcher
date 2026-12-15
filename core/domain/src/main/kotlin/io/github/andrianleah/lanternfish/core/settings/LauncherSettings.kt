package io.github.andrianleah.lanternfish.core.settings

data class LauncherSettings(
    val homeApps: List<String> = emptyList(),
    val showLastUsed: Boolean = true,
    val homeLayout: HomeLayout = HomeLayout.ROW,
    /** Columns of the grid layout, within [GRID_COLUMNS]. */
    val gridColumns: Int = 6,
    val clock: ClockFormat = ClockFormat.AUTO,
    val allAppsOrder: AllAppsOrder = AllAppsOrder.ALPHABETICAL,
    val showSystemApps: Boolean = false,
    val background: Background = Background.BLACK,
    val intensity: Intensity = Intensity.LOW,
    val tintFromApp: Boolean = true,
    /** The icon pack's package; [NO_ICON_PACK] for none. */
    val iconPack: String = DEFAULT_ICON_PACK,
    val missingIcon: MissingIcon = MissingIcon.MONOGRAM,
    val photoSeconds: Int = 20,
    val photoOrder: PhotoOrder = PhotoOrder.RANDOM,
    val portraits: PortraitMode = PortraitMode.PAIR,
    val captions: Boolean = true,
    val nightClockOnly: Boolean = true,
    /** Whether the launcher looks for updates by itself, once a day. */
    val checkUpdates: Boolean = true,
) {
    /** The icon pack to use, or null for none. */
    val chosenIconPack: String? get() = iconPack.ifEmpty { null }

    companion object {
        /** Lanternfish Icon Pack: the launcher's own icons, in their own app. */
        const val DEFAULT_ICON_PACK = "io.github.andrianleah.lanternfish.iconpack"

        /** "None": stored as its own value, since a missing value means [DEFAULT_ICON_PACK]. */
        const val NO_ICON_PACK = ""
    }
}
