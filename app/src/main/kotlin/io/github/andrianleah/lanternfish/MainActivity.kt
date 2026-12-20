package io.github.andrianleah.lanternfish

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.lifecycle.lifecycleScope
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
import io.github.andrianleah.lanternfish.core.ui.fullres.setFullResolutionContent
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.ui.LauncherRoot
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var navigator: LauncherNavigator
    @Inject lateinit var focusedApp: FocusedApp
    @Inject lateinit var entries: Set<@JvmSuppressWildcards FeatureEntry>
    @Inject lateinit var launcherLifecycle: LauncherLifecycle
    @Inject lateinit var currentSettings: CurrentSettings
    @Inject lateinit var catalogStore: CatalogStore
    @Inject lateinit var updates: LauncherUpdates

    override fun onCreate(savedInstanceState: Bundle?) {
        // The manifest's theme is only for the window the system shows while the process starts.
        setTheme(DsR.style.Theme_Launcher)
        super.onCreate(savedInstanceState)
        // A launcher never finishes on Back. Screens that handle Back register after this callback,
        // so they run first; Back that reaches here goes home with the stored focus.
        onBackPressedDispatcher.addCallback(this) { navigator.back() }
        // The navigator and the focused app outlive the activity: a new one starts on the home, or on the section the
        // intent names, with no card's tint or point left over. Not when it is recreated, which keeps what it showed.
        if (savedInstanceState == null) {
            navigator.navigate(Screen.Home)
            focusedApp.set(null)
            openSettingsSection(intent)
        }
        // Drawn at the display's own resolution where it is larger than the window, as on a Shield at 4K.
        val host = setFullResolutionContent { LauncherTheme { LauncherRoot(entries, navigator, currentSettings.settings) } }
        // At the resolution chosen in the settings, from the first frame once they are read, and at once when it changes.
        lifecycleScope.launch {
            currentSettings.settings.map { it.renderResolution.height }.distinctUntilChanged().collect { host.renderHeight = it }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) navigator.onHomePressed()
        openSettingsSection(intent)
    }

    override fun onResume() {
        super.onResume()
        // Whatever screen shows: the features refresh what changed while another app was in front.
        launcherLifecycle.onResume()
        // The held catalogue reads the last-used times again for the Recenti order, before any grid exists.
        catalogStore.refreshUsage()
        updates.onResume()
    }

    override fun onPause() {
        updates.onPause()
        super.onPause()
    }

    /** Opens the settings on the section named by [EXTRA_SETTINGS_SECTION]; an unknown name is ignored. */
    private fun openSettingsSection(intent: Intent) {
        val name = intent.getStringExtra(EXTRA_SETTINGS_SECTION) ?: return
        val section = SettingsSection.entries.firstOrNull { it.name == name } ?: return
        navigator.navigate(Screen.Settings(section))
    }
}
