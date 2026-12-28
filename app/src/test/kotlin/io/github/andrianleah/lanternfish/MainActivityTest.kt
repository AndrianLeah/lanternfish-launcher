package io.github.andrianleah.lanternfish

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.navigation.EXTRA_SETTINGS_SECTION
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.FocusedApp
import io.github.andrianleah.lanternfish.core.navigation.FocusedAppState
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherLifecycle
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.feature.screensaver.ScreensaverSettingsLink
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi", application = HiltTestApplication::class)
class MainActivityTest {
    @get:Rule val hilt = HiltAndroidRule(this)
    @get:Rule val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Inject lateinit var focusedApp: FocusedApp
    @Inject lateinit var entries: Set<@JvmSuppressWildcards FeatureEntry>
    @Inject lateinit var launcherLifecycle: LauncherLifecycle
    @Inject lateinit var navigator: LauncherNavigator
    @Inject lateinit var currentSettings: CurrentSettings
    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var updates: LauncherUpdates

    @Before fun setUp() {
        // Declared in the merged manifest by androidx.core; AppRepository's receiver needs it granted.
        shadowOf(context as Application)
            .grantPermissions("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        hilt.inject()
        // On black: an animated background draws forever, and the looper would never be idle.
        runBlocking { settingsStore.update { it.copy(background = Background.BLACK) } }
    }

    @Test
    fun backFromAnotherScreenKeepsStoredHomeFocus() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                navigator.navigate(Screen.AllApps, HomeFocus.Card("app.x"))
                activity.onBackPressedDispatcher.onBackPressed()
                assertEquals(Screen.Home, navigator.screen.value)
                assertEquals(HomeFocus.Card("app.x"), navigator.homeFocus.value)
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun backOnHomeKeepsLauncherOpen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                navigator.navigate(Screen.Home, HomeFocus.SettingsButton)
                activity.onBackPressedDispatcher.onBackPressed()
                assertEquals(Screen.Home, navigator.screen.value)
                assertEquals(HomeFocus.SettingsButton, navigator.homeFocus.value)
                assertFalse(activity.isFinishing)
            }
        }
    }

    private fun settingsIntent(section: String) =
        Intent(context, MainActivity::class.java).putExtra(EXTRA_SETTINGS_SECTION, section)

    @Test
    fun settingsSectionExtraOpensSettings() {
        ActivityScenario.launch<MainActivity>(settingsIntent("SCREENSAVER")).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(Screen.Settings(SettingsSection.SCREENSAVER), navigator.screen.value)
            }
        }
    }

    @Test
    fun settingsSectionExtraOnNewIntentOpensSettings() {
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            // An unknown section, from any app that sends one, is ignored.
            controller.newIntent(settingsIntent("NO_SUCH_SECTION"))
            assertEquals(Screen.Home, navigator.screen.value)
            controller.newIntent(settingsIntent("SCREENSAVER"))
            assertEquals(Screen.Settings(SettingsSection.SCREENSAVER), navigator.screen.value)
        }
    }

    @Test
    fun screensaverSettingsLinkOpensScreensaverSection() {
        // The system's screensaver settings open the link; it names no activity and finds this one by its launch.
        val started = Robolectric.buildActivity(ScreensaverSettingsLink::class.java).create().use { controller ->
            shadowOf(controller.get()).nextStartedActivity
        }
        assertEquals(MainActivity::class.java.name, started.component?.className)
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            controller.newIntent(started)
            assertEquals(Screen.Settings(SettingsSection.SCREENSAVER), navigator.screen.value)
        }
    }

    /** Leaves the process's navigator on All apps, with a card as the stored home focus. */
    private fun leaveOnAllApps() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { navigator.navigate(Screen.AllApps, HomeFocus.Card("app.x")) }
        }
    }

    @Test
    fun newActivityStartsOnHome() {
        leaveOnAllApps()
        // As when the system destroyed the stopped launcher and Back from an app starts it again.
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(Screen.Home, navigator.screen.value)
                assertEquals(HomeFocus.First, navigator.homeFocus.value)
            }
        }
    }

    @Test
    fun newActivityWithSettingsExtraOpensThatSection() {
        leaveOnAllApps()
        ActivityScenario.launch<MainActivity>(settingsIntent("SCREENSAVER")).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(Screen.Settings(SettingsSection.SCREENSAVER), navigator.screen.value)
                assertEquals(HomeFocus.First, navigator.homeFocus.value)
            }
        }
    }

    @Test
    fun everyResumeBumpsTheResumeSignal() {
        val before = launcherLifecycle.resumes.value
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            assertEquals(before + 1, launcherLifecycle.resumes.value)
            // Back from an app: whatever screen shows, the features hear of it.
            navigator.navigate(Screen.AllApps, HomeFocus.Card("app.x"))
            controller.pause().stop().restart().start().resume()
            assertEquals(before + 2, launcherLifecycle.resumes.value)
        }
    }

    @Test
    fun aRecreatedActivityStartsOnTheStoredSettings() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            // Off the main thread, which the hot copy's collector needs free.
            Thread { runBlocking { settingsStore.update { it.copy(showLastUsed = false) } } }
                .apply { start() }.join(5_000)
            // The hot copy follows the store; the main looper delivers it.
            val deadline = System.currentTimeMillis() + 5_000
            while (currentSettings.settings.value.showLastUsed && System.currentTimeMillis() < deadline) {
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10)
            }
            scenario.recreate()
            // What the new activity's root reads at its first frame: the stored settings, not the defaults (a background would keep the looper busy).
            scenario.onActivity { assertFalse(currentSettings.settings.value.showLastUsed) }
        }
    }

    @Test
    fun deviceLanguageDecides() {
        // Each translation on a device in its language; English on a Swedish one, which has none, and on an English
        // one: there is no setting.
        val languages = listOf(
            "it-rIT" to "Impostazioni",
            "de-rDE" to "Einstellungen",
            "ja-rJP" to "設定",
            "sv-rSE" to "Settings",
            "en-rUS" to "Settings",
        )
        for ((qualifiers, settings) in languages) {
            RuntimeEnvironment.setQualifiers("+$qualifiers")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { navigator.navigate(Screen.Settings(SettingsSection.HOME)) }
                compose.waitForIdle()
                compose.onNodeWithText(settings).assertIsDisplayed()
            }
        }
    }

    /** From one feature to another and back, with the system giving the focus away in between as it does without touch. */
    @Test
    fun theReportGoesBackToItsRow() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { navigator.navigate(Screen.Report) }
            compose.waitUntil(5_000) { compose.onAllNodesWithText("Done").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Done").assertIsFocused()
            compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
            compose.waitForIdle()
            assertEquals(Screen.Settings(SettingsSection.ABOUT, onReport = true), navigator.screen.value)
            compose.onNode(hasText("Report a problem") and isFocusable()).assertIsFocused()
        }
    }

    @Test
    fun homeIsAmongTheFeatureEntries() {
        assertTrue(entries.any { it.handles(Screen.Home) })
    }

    @Test
    fun everyScreenHasAFeatureEntry() {
        // A dropped @IntoSet binding would leave a blank screen while every other test stays green.
        val screens = listOf(Screen.AllApps, Screen.AddToHome, Screen.Report) + SettingsSection.entries.map { Screen.Settings(it) }
        for (screen in screens) assertTrue("No entry handles $screen", entries.any { it.handles(screen) })
    }

    @Test
    fun everyScreenHasExactlyOneFeatureEntry() {
        // The shell draws the first entry that handles the screen, from a set with no order: a second would race it.
        for (screen in everyScreen()) {
            val handling = entries.filter { it.handles(screen) }.map { it.javaClass.simpleName }
            assertEquals("Entries for $screen: $handling", 1, handling.size)
        }
    }

    /** Every screen there is, each settings section included. */
    private fun everyScreen(): List<Screen> {
        val screens =
            listOf(Screen.Home, Screen.AllApps, Screen.AddToHome, Screen.Report) + SettingsSection.entries.map { Screen.Settings(it) }
        // Stops compiling when a kind of screen is added: list its values above too.
        for (screen in screens) {
            when (screen) {
                Screen.Home, Screen.AllApps, Screen.AddToHome, Screen.Report, is Screen.Settings -> Unit
            }
        }
        return screens
    }

    @Test
    fun newActivityClearsTheFocusedApp() {
        // As the previous activity's home left it: a tinted card with its centre.
        focusedApp.set(FocusedAppState("app.x", Argb(0xFF1E88E5.toInt()), Offset(480f, 760f)))
        Robolectric.buildActivity(MainActivity::class.java).create().use {
            assertNull(focusedApp.state.value)
        }
    }

    @Test
    fun recreatedActivityKeepsItsScreen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { navigator.navigate(Screen.AllApps, HomeFocus.Card("app.x")) }
            // A configuration change: the screen stays as it was.
            scenario.recreate()
            scenario.onActivity { activity ->
                assertEquals(Screen.AllApps, navigator.screen.value)
                assertEquals(HomeFocus.Card("app.x"), navigator.homeFocus.value)
            }
        }
    }

    @Test
    fun homeFromAnotherScreenGoesHome() {
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            for (screen in listOf(Screen.AllApps, Screen.Settings(SettingsSection.ICONS))) {
                navigator.navigate(screen, HomeFocus.Card("app.x"))
                val signal = navigator.homeSignal.value
                controller.newIntent(home)
                assertEquals(Screen.Home, navigator.screen.value)
                assertEquals(HomeFocus.First, navigator.homeFocus.value)
                assertEquals(signal + 1, navigator.homeSignal.value)
            }
        }
    }

    /** The updater must know when another app is in front: Android's installer never opens over it. */
    @Test
    fun theUpdaterFollowsTheActivity() {
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            controller.pause().resume()
            assertEquals(listOf("resume", "pause", "resume"), (updates as FakeLauncherUpdates).calls)
        }
    }
}
