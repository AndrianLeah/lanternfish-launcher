package io.github.andrianleah.lanternfish.feature.apps

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherNavigator
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val A = "app.a"
private const val B = "app.b"

/** The app grids as their entry shows them: where Back, and a grid running empty, lead. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class AppsEntryTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val navigator = FakeLauncherNavigator()
    private val store = ViewModelStore()

    /** The stores' scope, on the main looper as the app's is; icons resolve there too. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val settingsStore = inMemorySettingsStore()
    private val installedApps = FakeInstalledApps(listOf(testApp(A, "Alfa"), testApp(B, "Bravo")))
    private val appActions = FakeAppActions()

    @After fun tearDown() {
        store.clear()
        scope.cancel()
    }

    private fun show(screen: Screen, home: List<String> = emptyList(), tiles: Boolean = true) {
        runBlocking { settingsStore.update { it.copy(homeApps = home) } }
        val catalogStore = CatalogStore(
            settingsStore, installedApps, FakeAppIcons(), FakeUsageStatsSource(), "launcher", scope, Dispatchers.Main.immediate,
        )
        val homeAppsStore = HomeAppsStore(settingsStore, installedApps, catalogStore, scope)
        val factory = viewModelFactory {
            initializer { AppsViewModel(catalogStore, homeAppsStore, appActions) }
        }
        val vm = ViewModelProvider(store, factory)[AppsViewModel::class.java]
        navigator.screen.value = screen
        rule.setContent { LauncherTheme { AppsRoute(screen, vm, navigator) } }
        // The first catalogue: the grid has its first tile.
        if (tiles) rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithTagCount(AppsTags.tile(A)) > 0 || rule.onAllNodesWithTagCount(AppsTags.tile(B)) > 0
        }
        rule.waitForIdle()
    }

    private fun ComposeContentTestRule.onAllNodesWithTagCount(tag: String) =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    @Test
    fun entryHandlesTheTwoGrids() {
        val entry = AppsEntry(navigator)
        assertTrue(entry.handles(Screen.AllApps))
        assertTrue(entry.handles(Screen.AddToHome))
        for (screen in listOf(Screen.Home, Screen.Settings(SettingsSection.HOME))) assertFalse(entry.handles(screen))
    }

    /** With every app on the home there is nothing to add: the screen says so, and Back still works with nothing in focus. */
    @Test
    fun addToHomeSaysWhenEveryAppIsThere() {
        show(Screen.AddToHome, home = listOf(A, B), tiles = false)
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodes(hasText("Every app is already on your home screen.")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodes(hasText("not on home yet", substring = true)).assertCountEquals(0)
        rule.pressBackKey()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.AddCard, navigator.homeFocus.value)
    }

    /** The top of the tile for [pkg] in the root, or null while it is not composed. */
    private fun tileTop(pkg: String): Float? =
        rule.onAllNodes(hasTestTag(AppsTags.tile(pkg))).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top

    @Test
    fun aReopenedGridStartsOnItsFirstTileAtTheTop() {
        // Seven rows of seven: more than the screen holds.
        val names = (0 until 49).map { "app.%02d".format(it) }
        installedApps.apps.value = names.map { testApp(it) }
        val catalogStore = CatalogStore(
            settingsStore, installedApps, FakeAppIcons(), FakeUsageStatsSource(), "launcher", scope, Dispatchers.Main.immediate,
        )
        val homeAppsStore = HomeAppsStore(settingsStore, installedApps, catalogStore, scope)
        val factory = viewModelFactory {
            initializer { AppsViewModel(catalogStore, homeAppsStore, appActions) }
        }
        val vm = ViewModelProvider(store, factory)[AppsViewModel::class.java]
        navigator.screen.value = Screen.AllApps
        // As the shell shows a grid: only while it is the screen, and with no saveable state kept for it.
        rule.setContent {
            LauncherTheme {
                val screen by navigator.screen.collectAsState()
                if (screen == Screen.AllApps) AppsRoute(screen, vm, navigator)
            }
        }
        val first = names.first()
        fun firstTileFocused() = rule.waitUntil(timeoutMillis = 5_000) {
            runCatching { rule.onNodeWithTag(AppsTags.tile(first)).assertIsFocused() }.isSuccess
        }
        firstTileFocused()
        val top = tileTop(first)

        // Down the grid until it has scrolled, then Back to the home.
        repeat(5) { press(Key.DirectionDown) }
        assertNotEquals(top, tileTop(first))
        rule.pressBackKey()
        assertEquals(Screen.Home, navigator.screen.value)

        // Opened again, it starts over: the first tile has focus, at the top.
        navigator.navigate(Screen.AllApps)
        firstTileFocused()
        assertEquals(top, tileTop(first))
    }

    @Test
    fun backFromAllAppsReturnsToItsButton() {
        show(Screen.AllApps)
        rule.pressBackKey()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.AllAppsButton, navigator.homeFocus.value)
    }

    @Test
    fun backFromAddToHomeWithNothingAddedReturnsToTheAddCard() {
        show(Screen.AddToHome)
        rule.pressBackKey()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.AddCard, navigator.homeFocus.value)
    }

    @Test
    fun backFromAddToHomeReturnsToTheLastAddedCard() {
        show(Screen.AddToHome)
        press(Key.DirectionCenter)
        rule.waitUntil(timeoutMillis = 5_000) { rule.onAllNodesWithTagCount(AppsTags.tile(A)) == 0 }
        press(Key.DirectionCenter)
        // Both added: the grid ran empty, which is a Back with the last one added.
        rule.waitUntil(timeoutMillis = 5_000) { navigator.screen.value == Screen.Home }
        assertEquals(HomeFocus.Card(B), navigator.homeFocus.value)
    }

    @Test
    fun backFromAddToHomeAfterOneAddReturnsToThatCard() {
        show(Screen.AddToHome)
        press(Key.DirectionCenter)
        rule.waitUntil(timeoutMillis = 5_000) { rule.onAllNodesWithTagCount(AppsTags.tile(A)) == 0 }
        rule.pressBackKey()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.Card(A), navigator.homeFocus.value)
    }
}
