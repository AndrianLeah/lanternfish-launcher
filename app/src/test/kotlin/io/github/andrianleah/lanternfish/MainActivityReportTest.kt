package io.github.andrianleah.lanternfish

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.ViewGroup
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Lazy
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.andrianleah.lanternfish.core.navigation.EXTRA_SETTINGS_SECTION
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.report.Notice
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.testing.FakeReports
import io.github.andrianleah.lanternfish.core.testing.FakeScreenWatch
import io.github.andrianleah.lanternfish.core.testing.stillAnimations
import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The start after a crash: its page has the launcher to itself, and what may crash is made only once it is left. */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi", application = HiltTestApplication::class)
class MainActivityReportTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val crash = Notice.Crash(FakeReports.CRASHED)
    private val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

    @Inject lateinit var navigator: LauncherNavigator
    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var updates: LauncherUpdates

    @Before fun setUp() {
        shadowOf(context as Application)
            .grantPermissions("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        context.stillAnimations()
        Settings.Global.putInt(context.contentResolver, Settings.Global.BOOT_COUNT, 7)
        TestReportModule.screens = FakeScreenWatch()
        hilt.inject()
        runBlocking { settingsStore.update { it.copy(background = Background.BLACK) } }
    }

    @After fun nothingMoreToShow() {
        TestReportModule.reports = FakeReports()
    }

    private fun starting(vararg notices: Notice, test: (ActivityController<MainActivity>) -> Unit) {
        val reports = FakeReports(notices.toList())
        TestReportModule.reports = reports
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            compose.waitUntil(5_000) { notices.first() in reports.shown }
            test(controller)
        }
    }

    private fun press(key: Key, times: Int = 1) = repeat(times) {
        compose.onRoot().performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    private val calls get() = (updates as FakeLauncherUpdates).calls
    private val ActivityController<MainActivity>.showsTheLauncher
        get() = get().findViewById<ViewGroup>(android.R.id.content).getChildAt(0) is FullResolutionHost
    private val playedBoot get() = context.getSharedPreferences("start", Context.MODE_PRIVATE).getInt("played_boot", 0)

    /** What crashed may be any part of the launcher: made with the activity, it would crash before the code shows. */
    @Test
    fun theActivityIsGivenNothingButTheReportsAtOnce() {
        val eager = MainActivity::class.java.declaredFields
            .filter { it.isAnnotationPresent(Inject::class.java) && it.type != Lazy::class.java }.map { it.name }
        assertEquals(setOf("reports", "screens"), eager.toSet())
    }

    @Test
    fun theLauncherBeginsOnceThePageIsLeft() = starting(crash) { controller ->
        assertFalse(controller.showsTheLauncher)
        assertEquals("the updates sleep", emptyList<String>(), calls)
        controller.pause().resume()
        assertEquals(emptyList<String>(), calls)
        press(Key.DirectionCenter)
        assertTrue(controller.showsTheLauncher)
        assertEquals("as if it had just come back", listOf("resume"), calls)
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals("the start's motion had its turn", 7, playedBoot)
        controller.pause()
        assertEquals(listOf("resume", "pause"), calls)
    }

    /** Its parts may crash before it is composed: that is a home that closed as it opened, and no longer the page. */
    @Test
    fun theHomeIsNamedBeforeAnyOfItIsMade() = starting(crash) {
        var made: Boolean? = null
        TestReportModule.screens.onScreen = { name -> if (name == "Home (home)") made = it.showsTheLauncher }
        press(Key.DirectionCenter)
        assertEquals(false, made)
        assertEquals("and by its style once that is known", "Home, ", TestReportModule.screens.screens.last().take(6))
    }

    @Test
    fun theHomeKeyLeavesThePage() = starting(crash) { controller ->
        controller.newIntent(home)
        compose.waitForIdle()
        assertTrue(controller.showsTheLauncher)
        assertEquals(Screen.Home, navigator.screen.value)
    }

    /** The device's own settings may ask for a section meanwhile: it opens after the page. */
    @Test
    fun aSectionAskedForMeanwhileOpensAfterThePage() = starting(crash) { controller ->
        controller.newIntent(Intent(context, MainActivity::class.java).putExtra(EXTRA_SETTINGS_SECTION, "SCREENSAVER"))
        compose.waitForIdle()
        assertFalse(controller.showsTheLauncher)
        press(Key.DirectionCenter)
        assertEquals(Screen.Settings(SettingsSection.SCREENSAVER), navigator.screen.value)
    }

    @Test
    fun aRecreatedActivityKeepsThePage() = starting(crash) { controller ->
        controller.recreate()
        compose.waitForIdle()
        assertFalse(controller.showsTheLauncher)
        compose.onNodeWithText("Lanternfish Launcher closed unexpectedly").assertIsDisplayed()
    }

    @Test
    fun theLaunchersSettingsOpenWithoutTheHome() = starting(Notice.KeepsClosing) { controller ->
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertTrue(controller.showsTheLauncher)
        assertEquals(Screen.Settings(SettingsSection.HOME), navigator.screen.value)
        assertEquals("no home among the screens that showed", listOf("Keeps closing", "Settings", "Settings, Home"), TestReportModule.screens.screens)
    }

    @Test
    fun theDevicesSettingsAreAndroids() = starting(Notice.KeepsClosing) { controller ->
        press(Key.DirectionDown, times = 2)
        press(Key.DirectionCenter)
        assertEquals(Settings.ACTION_SETTINGS, shadowOf(controller.get()).nextStartedActivity.action)
        assertFalse(controller.showsTheLauncher)
    }
}
