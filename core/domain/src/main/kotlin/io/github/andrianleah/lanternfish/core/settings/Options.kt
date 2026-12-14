package io.github.andrianleah.lanternfish.core.settings

/** AUTO follows the device's 24-hour setting; H24 and H12 are the user's own choice. */
enum class ClockFormat { AUTO, H24, H12 }

/** Whether the time shows in 24 hours: the device's own setting for [ClockFormat.AUTO], else the stored choice. */
fun ClockFormat.uses24Hour(device24Hour: Boolean): Boolean = when (this) {
    ClockFormat.AUTO -> device24Hour
    ClockFormat.H24 -> true
    ClockFormat.H12 -> false
}

enum class AllAppsOrder { ALPHABETICAL, RECENT }

/** How the home shows its apps: one row of cards, or a grid of tiles two rows tall that scrolls by rows. */
enum class HomeLayout { ROW, GRID }

/** The grid's column counts the user can pick. */
val GRID_COLUMNS = 3..8

enum class Background { BLACK, AURORA, NEBULA, MATRIX }

enum class Intensity(val gain: Float) {
    LOW(0.55f),
    MEDIUM(0.8f),
    HIGH(1f),
}

enum class MissingIcon { MONOGRAM, APP_ICON }

enum class PhotoOrder { RANDOM, NEWEST, OLDEST }

enum class PortraitMode { PAIR, SINGLE }

val PHOTO_SECONDS = listOf(10, 20, 30, 60)
