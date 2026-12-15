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

/**
 * The look of the home, in the order they are offered. STAGE gives the whole screen to the focused app, over a dock of
 * the others; BLOCKS is a row of cards, each in its app's colour, the focused one a solid block; BOARD is a board of
 * tiles of different sizes.
 */
enum class HomeStyle { STAGE, BLOCKS, BOARD }

/** How many cells of the board an app's tile takes. */
enum class TileSize(val columns: Int, val rows: Int) {
    LARGE(2, 2),
    WIDE(2, 1),
    SMALL(1, 1),
}

/**
 * What is behind the home's blocks; the other styles fill the screen themselves. MOSAIC, BADGES, RINGS and SHAPE are made of the app icons' Material shapes, in the focused
 * app's colour; AURORA, NEBULA and MATRIX are the animated scenes; PHOTO shows the user's own pictures.
 */
enum class Background {
    BLACK,
    MOSAIC,
    BADGES,
    RINGS,
    SHAPE,
    PHOTO,
    AURORA,
    NEBULA,
    MATRIX,
    ;

    /** Drawn by a shader, on a surface that lies under the window. */
    val isAnimated: Boolean get() = this != BLACK && this != PHOTO

    /** Made of the app icons' shapes. */
    val hasShapes: Boolean get() = this == MOSAIC || this == BADGES || this == RINGS || this == SHAPE
}

enum class Intensity(val gain: Float) {
    LOW(0.55f),
    MEDIUM(0.8f),
    HIGH(1f),
}

enum class MissingIcon { MONOGRAM, APP_ICON }

/**
 * The look of the screensaver. WINDOW shows each photo inside a shape, beside a huge clock; OPENING fills the screen with
 * it, each new one opening out of the clock; ALBUM shows three at once, with the clock as a tile.
 */
enum class ScreensaverStyle { WINDOW, OPENING, ALBUM }

enum class PhotoOrder { RANDOM, NEWEST, OLDEST }

enum class PortraitMode { PAIR, SINGLE }

val PHOTO_SECONDS = listOf(10, 20, 30, 60)

/** How long a photo stays behind the home, in minutes; [ONE_PHOTO] keeps the chosen one. */
val BACKGROUND_PHOTO_MINUTES = listOf(1, 5, 15, 60, MINUTES_A_DAY)

/** A new photo each day, at midnight. */
const val MINUTES_A_DAY = 24 * 60

/** Always the same photo behind the home. */
const val ONE_PHOTO = 0
