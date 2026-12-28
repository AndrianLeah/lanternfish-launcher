package io.github.andrianleah.lanternfish

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.navigation.EXTRA_SETTINGS_SECTION
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.FocusedApp
import io.github.andrianleah.lanternfish.core.navigation.LauncherLifecycle
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.ui.fullres.setFullResolutionContent
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.feature.home.StartGate
import io.github.andrianleah.lanternfish.feature.report.BeforeHome
import io.github.andrianleah.lanternfish.ui.LauncherRoot
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var reports: Reports
    @Inject lateinit var screens: ScreenWatch

    // The rest is made as the launcher opens, after what a crash leaves to show: it may be what crashed.
    @Inject lateinit var navigator: Lazy<LauncherNavigator>
    @Inject lateinit var focusedApp: Lazy<FocusedApp>
    @Inject lateinit var entries: Lazy<Set<@JvmSuppressWildcards FeatureEntry>>
    @Inject lateinit var launcherLifecycle: Lazy<LauncherLifecycle>
    @Inject lateinit var currentSettings: Lazy<CurrentSettings>
    @Inject lateinit var catalogStore: Lazy<CatalogStore>
    @Inject lateinit var updates: Lazy<LauncherUpdates>
    @Inject lateinit var startGate: Lazy<StartGate>

    /** Whether the launcher itself is there, with nothing left to show before it. */
    private var opened = false
    private var homePresses by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // The manifest's theme is only for the window the system shows while the process starts.
        setTheme(DsR.style.Theme_Launcher)
        super.onCreate(savedInstanceState)
        // A launcher never finishes on Back. Screens that handle Back register after this callback,
        // so they run first; Back that reaches here goes home with the stored focus.
        onBackPressedDispatcher.addCallback(this) { if (opened) navigator.get().back() }
        val isNew = savedInstanceState == null
        if (reports.waiting) showBefore(isNew) else open(isNew)
    }

    /** What there may be to show before the launcher, in the plain window: its 4K layer may be what crashed. */
    private fun showBefore(isNew: Boolean) {
        // Until it is known, the window looks as it does while the process starts.
        window.setBackgroundDrawableResource(R.drawable.start_window)
        fun go(afterPage: Boolean, screen: Screen? = null) {
            window.setBackgroundDrawableResource(android.R.color.black)
            // Who has just seen why the launcher closed is let into the home at once.
            if (afterPage) startGate.get().passed()
            open(isNew, screen)
        }
        setContent {
            LauncherTheme {
                BeforeHome(
                    reports, screens, homePresses,
                    onHome = { afterPage -> go(afterPage) },
                    onSettings = { go(afterPage = true, Screen.Settings(SettingsSection.HOME)) },
                    onDeviceSettings = ::openDeviceSettings,
                )
            }
        }
    }

    /** The launcher, on [screen]. */
    private fun open(isNew: Boolean, screen: Screen? = null) {
        opened = true
        val asked = screen ?: if (isNew) sectionIn(intent)?.let { Screen.Settings(it) } else null
        // Named before any of it is made: a home that crashes as its parts are made has closed as it opened.
        if (asked == null) screens.screen("Home", home = true) else screens.screen("Settings")
        // The navigator and the focused app outlive the activity: a new one starts on the home, or on the section the
        // intent names, with no card's tint or point left over. Not when it is recreated, which keeps what it showed.
        if (isNew) {
            navigator.get().navigate(Screen.Home)
            focusedApp.get().set(null)
        }
        asked?.let { navigator.get().navigate(it) }
        // Drawn at the display's own resolution where it is larger than the window, as on a Shield at 4K.
        val host = setFullResolutionContent {
            LauncherTheme { LauncherRoot(entries.get(), navigator.get(), currentSettings.get().settings, screens) }
        }
        // At the resolution chosen in the settings, from the first frame once they are read, and at once when it changes.
        lifecycleScope.launch {
            currentSettings.get().settings.map { it.renderResolution.height }.distinctUntilChanged().collect { host.renderHeight = it }
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) onLauncherResumed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val isHome = intent.hasCategory(Intent.CATEGORY_HOME)
        if (!opened) {
            // A section it names opens with the launcher.
            setIntent(intent)
            if (isHome) homePresses++
            return
        }
        if (isHome) navigator.get().onHomePressed()
        sectionIn(intent)?.let { navigator.get().navigate(Screen.Settings(it)) }
    }

    override fun onResume() {
        super.onResume()
        if (opened) onLauncherResumed()
    }

    private fun onLauncherResumed() {
        // Whatever screen shows: the features refresh what changed while another app was in front.
        launcherLifecycle.get().onResume()
        // The held catalogue reads the last-used times again for the Recent order, before any grid exists.
        catalogStore.get().refreshUsage()
        updates.get().onResume()
    }

    override fun onPause() {
        if (opened) updates.get().onPause()
        super.onPause()
    }

    /** The section of the settings named by [EXTRA_SETTINGS_SECTION]; an unknown name is ignored. */
    private fun sectionIn(intent: Intent): SettingsSection? {
        val name = intent.getStringExtra(EXTRA_SETTINGS_SECTION) ?: return null
        return SettingsSection.entries.firstOrNull { it.name == name }
    }

    /** Android's own, straight from here: what the launcher opens apps with isn't made yet. */
    private fun openDeviceSettings() {
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            // A device without them: the page stays.
        }
    }
}
