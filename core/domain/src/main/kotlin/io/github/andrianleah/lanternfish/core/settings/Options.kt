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

enum class Background { BLACK, AURORA, NEBULA, MATRIX }

enum class Intensity(val gain: Float) {
    BASSA(0.55f),
    MEDIA(0.8f),
    ALTA(1f),
}

enum class MissingIcon { MONOGRAM, APP_ICON }

enum class PhotoOrder { RANDOM, NEWEST, OLDEST }

enum class PortraitMode { PAIR, SINGLE }

val PHOTO_SECONDS = listOf(10, 20, 30, 60)
