package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.report.ScreenWatch

/** Remembers the names of the screens it hears of, the home's with a mark, and of the screensavers, null as one goes. */
class FakeScreenWatch : ScreenWatch {
    val screens = mutableListOf<String>()
    val screensavers = mutableListOf<String?>()

    /** As it hears of one. */
    var onScreen: (String) -> Unit = {}

    override fun screen(name: String, home: Boolean) {
        screens += if (home) "$name (home)" else name
        onScreen(screens.last())
    }

    override fun screensaver(style: String?) {
        screensavers += style
    }
}
