package io.github.andrianleah.lanternfish.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.feature.background.LauncherBackground
import kotlinx.coroutines.flow.StateFlow

private const val HOME_STATE = "home"

/**
 * The launcher's frame: the background, then the navigator's current screen, shown by the first of the features'
 * [entries] that handles it. [settings] hold the stored settings from the first frame, so that a recreated activity
 * draws the stored background at once. [screens] hears which one shows.
 */
@Composable
fun LauncherRoot(entries: Set<FeatureEntry>, navigator: LauncherNavigator, settings: StateFlow<LauncherSettings>, screens: ScreenWatch) {
    val screen by navigator.screen.collectAsStateWithLifecycle()
    val current by settings.collectAsStateWithLifecycle()
    // As it is composed, not after: a screen that crashes in its first composition is named too.
    val name = screenName(screen, current)
    remember(name) { name.also { screens.screen(it, home = screen == Screen.Home) } }
    // Keeps the home's row position and current card while another screen is shown.
    val homeState = rememberSaveableStateHolder()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val backgroundRuns = screen == Screen.Home && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    Box(
        Modifier
            .fillMaxSize()
            // The background's surface lies under the window: nothing may paint over it while it runs.
            .then(
                if (backgroundRuns && current.homeBackground.isAnimated) {
                    Modifier
                } else {
                    Modifier.background(LauncherTheme.neutral.background)
                },
            ),
    ) {
        LauncherBackground(current.copy(background = current.homeBackground), visible = screen == Screen.Home, running = backgroundRuns)
        val entry = entries.firstOrNull { it.handles(screen) } ?: return@Box
        if (screen == Screen.Home) {
            homeState.SaveableStateProvider(HOME_STATE) { entry.Content(screen) }
        } else {
            // Nothing is kept for the other screens: a grid opened again starts at its top, on its first tile.
            key(entry) { entry.Content(screen) }
        }
    }
}
