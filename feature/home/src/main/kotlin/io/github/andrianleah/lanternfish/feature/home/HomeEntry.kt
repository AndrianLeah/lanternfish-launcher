package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.FocusedApp
import io.github.andrianleah.lanternfish.core.navigation.FocusedAppState
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.text.ClockText
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.core.ui.clockUses24Hour
import io.github.andrianleah.lanternfish.core.ui.minuteTicker
import kotlinx.coroutines.flow.Flow
import java.time.ZonedDateTime
import javax.inject.Inject

/** The home, as the shell shows it for [Screen.Home]. */
internal class HomeEntry @Inject constructor(
    private val navigator: LauncherNavigator,
    private val focusedApp: FocusedApp,
) : FeatureEntry {
    override fun handles(screen: Screen): Boolean = screen == Screen.Home

    @Composable
    override fun Content(screen: Screen) {
        HomeRoute(hiltViewModel(), navigator, focusedApp)
    }
}

/**
 * The home over [vm], once its cards are ready; [minutes] ticks the clock, and the 24-hour setting is read again on
 * every tick. Focus lands where the [navigator] says; the toolbar and the Add card navigate from there, and every
 * focus change goes to [focusedApp].
 */
@Composable
internal fun HomeRoute(
    vm: HomeViewModel,
    navigator: LauncherNavigator,
    focusedApp: FocusedApp,
    minutes: Flow<ZonedDateTime> = minuteTicker(),
) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    if (!ready) return
    val cards by vm.cards.collectAsStateWithLifecycle()
    val clock by vm.clock.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val updateAvailable by vm.updateAvailable.collectAsStateWithLifecycle()
    val h24 = clockUses24Hour(clock)
    val text = rememberLocalizedText()
    val homeFocus by navigator.homeFocus.collectAsStateWithLifecycle()
    val homeSignal by navigator.homeSignal.collectAsStateWithLifecycle()
    val ticker = remember { minutes }
    val now by ticker.collectAsStateWithLifecycle(initialValue = remember { ZonedDateTime.now() })

    HomeScreen(
        cards = cards,
        time = ClockText.time(now.toLocalTime(), h24),
        date = text.homeDate(now.toLocalDate()),
        h24 = h24,
        initialFocus = homeFocus,
        homeSignal = homeSignal,
        onLaunch = vm::launch,
        onAdd = { navigator.navigate(Screen.AddToHome, HomeFocus.AddCard) },
        onAllApps = { navigator.navigate(Screen.AllApps, focusedApp.rowFocus()) },
        onSettings = { navigator.navigate(Screen.Settings(SettingsSection.HOME), focusedApp.rowFocus()) },
        onMove = vm::move,
        onRemove = vm::remove,
        onAppInfo = vm::openAppInfo,
        onFocusChanged = { card, centre -> focusedApp.set(FocusedAppState(card?.packageName, card?.brand, centre)) },
        layout = layout.first,
        columns = layout.second,
        updateAvailable = updateAvailable,
    )
}

/**
 * The row item last in focus, as the home's focus for the way back from a screen the toolbar opened: a card, the Add
 * card (no package), or the first card before the home has reported any.
 */
private fun FocusedApp.rowFocus(): HomeFocus {
    val focused = state.value ?: return HomeFocus.First
    return focused.packageName?.let { HomeFocus.Card(it) } ?: HomeFocus.AddCard
}
