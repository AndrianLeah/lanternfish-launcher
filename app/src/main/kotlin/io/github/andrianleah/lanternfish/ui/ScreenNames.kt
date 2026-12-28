package io.github.andrianleah.lanternfish.ui

import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings

/** What a report calls [screen]: its kind, and of the home how it is drawn, which is what may crash. Nothing it shows is in it. */
internal fun screenName(screen: Screen, settings: LauncherSettings): String = when (screen) {
    Screen.Home -> "Home, ${settings.homeStyle.word}" + settings.homeBackground.let { if (it == Background.BLACK) "" else " with ${it.word}" }
    Screen.AllApps -> "All apps"
    Screen.AddToHome -> "Add to home"
    is Screen.Settings -> "Settings, ${screen.section.word}"
}

/** Its own name, as a word. */
private val Enum<*>.word get() = name.lowercase().replaceFirstChar(Char::uppercase)
