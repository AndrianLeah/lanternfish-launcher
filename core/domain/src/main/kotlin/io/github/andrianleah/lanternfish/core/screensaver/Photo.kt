package io.github.andrianleah.lanternfish.core.screensaver

/** A photo to show. [width] and [height] are already corrected for rotation. */
data class Photo(
    val id: Long,
    val uri: String,
    val width: Int,
    val height: Int,
    val takenAtMillis: Long?,
    /** The file's name. */
    val name: String = "",
) {
    val isPortrait: Boolean get() = height > width
}

sealed interface Slide {
    data class Single(val photo: Photo) : Slide

    data class Duo(val left: Photo, val right: Photo) : Slide
}
