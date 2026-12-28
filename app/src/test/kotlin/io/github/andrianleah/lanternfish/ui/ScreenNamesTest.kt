package io.github.andrianleah.lanternfish.ui

import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Test

/** What a report calls each screen: its kind and how it is drawn, in English in every language, and nothing it shows. */
class ScreenNamesTest {
    private fun name(screen: Screen, settings: LauncherSettings = LauncherSettings()) = screenName(screen, settings)

    @Test
    fun theHomeSaysItsStyleAndWhatMovesBehindIt() {
        assertEquals("Home, Stage", name(Screen.Home, LauncherSettings(homeStyle = HomeStyle.STAGE, background = Background.AURORA)))
        assertEquals("Home, Blocks with Aurora", name(Screen.Home, LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.AURORA)))
        assertEquals("Home, Blocks", name(Screen.Home, LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.BLACK)))
        assertEquals("Home, Board", name(Screen.Home, LauncherSettings(homeStyle = HomeStyle.BOARD)))
    }

    @Test
    fun theOthersSayWhichTheyAre() {
        assertEquals("All apps", name(Screen.AllApps))
        assertEquals("Add to home", name(Screen.AddToHome))
        assertEquals("Settings, About", name(Screen.Settings(SettingsSection.ABOUT)))
        assertEquals("Report", name(Screen.Report))
    }
}
