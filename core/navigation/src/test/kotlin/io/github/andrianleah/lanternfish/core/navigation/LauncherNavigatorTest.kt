package io.github.andrianleah.lanternfish.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherNavigatorTest {
    private val navigator: LauncherNavigator = LauncherNavigatorImpl()

    @Test
    fun navigateSetsFocusAndScreen() {
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.First, navigator.homeFocus.value)

        navigator.navigate(Screen.AllApps, HomeFocus.Card("app.x"))
        assertEquals(Screen.AllApps, navigator.screen.value)
        assertEquals(HomeFocus.Card("app.x"), navigator.homeFocus.value)

        // Without a focus, the home's first card.
        navigator.navigate(Screen.Settings(SettingsSection.ICONS))
        assertEquals(Screen.Settings(SettingsSection.ICONS), navigator.screen.value)
        assertEquals(HomeFocus.First, navigator.homeFocus.value)
    }

    @Test
    fun backKeepsStoredFocus() {
        navigator.navigate(Screen.AddToHome, HomeFocus.AddCard)
        navigator.back()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.AddCard, navigator.homeFocus.value)
        assertEquals(0, navigator.homeSignal.value)
    }

    @Test
    fun backOnHomeDoesNothing() {
        navigator.navigate(Screen.Home, HomeFocus.SettingsButton)
        navigator.back()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.SettingsButton, navigator.homeFocus.value)
        assertEquals(0, navigator.homeSignal.value)
    }

    @Test
    fun homePressedResetsAndBumpsSignal() {
        assertEquals(0, navigator.homeSignal.value)
        navigator.navigate(Screen.Settings(SettingsSection.SCREENSAVER), HomeFocus.Card("app.x"))
        navigator.onHomePressed()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.First, navigator.homeFocus.value)
        assertEquals(1, navigator.homeSignal.value)

        // On the home too: the home resets itself on the signal.
        navigator.navigate(Screen.Home, HomeFocus.AllAppsButton)
        navigator.onHomePressed()
        assertEquals(HomeFocus.First, navigator.homeFocus.value)
        assertEquals(2, navigator.homeSignal.value)
    }
}
