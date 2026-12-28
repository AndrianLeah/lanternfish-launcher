package io.github.andrianleah.lanternfish.core.report

/** Who hears which screen shows, so that a crash can say where it was. */
interface ScreenWatch {
    /**
     * A screen of the launcher is about to show, by its [name] alone, which is one of the launcher's own: never an app's, a
     * photo's or a folder's. The [home] says so of itself: a crash as it opens is counted.
     */
    fun screen(name: String, home: Boolean = false)

    /** The screensaver shows, in its [style], or no longer. Android's own is no activity, so nobody else says so. */
    fun screensaver(style: String?)
}

/** What a report calls an option of the launcher: its own name, as a word. */
val Enum<*>.word: String get() = name.lowercase().replaceFirstChar(Char::uppercase)
