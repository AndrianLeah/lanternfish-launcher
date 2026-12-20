package io.github.andrianleah.lanternfish.feature.home

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import io.github.andrianleah.lanternfish.designsystem.components.StartScreen
import kotlinx.coroutines.flow.Flow
import java.time.ZonedDateTime
import kotlin.coroutines.CoroutineContext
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
 * The home over [vm], under the start screen until it is drawn and revealed: the launcher's name on black stands while
 * the app loads; once the home has been drawn under it and the app is quiet, Confluenza's beams form the fish, which
 * opens it, on the first start of a boot ([HomeViewModel.startMotion]); on any other the name fades over the home. On
 * the way back from another screen the cards are there from the first frame, and so is the home.
 *
 * While the start shows, every key is its own: it ends the start sooner ([StartClock.skip]) and does nothing else. A key
 * pressed then stays the start's until it is released, so its repeats and its release, which TV clicks act on, never
 * reach the home.
 */
@Composable
internal fun HomeRoute(
    vm: HomeViewModel,
    navigator: LauncherNavigator,
    focusedApp: FocusedApp,
    minutes: Flow<ZonedDateTime> = minuteTicker(),
) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    val effects = rememberCoroutineScope()
    val clock = remember {
        StartClock(loaded = ready, still = effects.coroutineContext.motionIsOff(), playsMotion = vm.startMotion)
    }
    // Tells the system when the start is over: the log then says how long it took ("Fully drawn").
    ReportDrawnWhen { clock.revealed }
    LaunchedEffect(clock) { clock.still = coroutineContext.motionIsOff() }
    LaunchedEffect(ready) {
        if (!ready || !clock.running) return@LaunchedEffect
        // Nothing moves while the app loads. From the home's first frame the clock waits for the app to be quiet, then
        // runs the motion, the reveal and the home's entrance.
        val frame: (Long) -> Unit = clock::onFrame
        while (clock.running) withFrameNanos(frame)
    }
    val starting by remember { derivedStateOf { clock.showsStart } }
    val entering by remember { derivedStateOf { clock.entering } }
    val entrance = remember { Entrance { clock.entranceSeconds } }
    val startFocus = remember { FocusRequester() }
    val held = remember { HashSet<Key>() }
    Box(
        Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            when {
                starting -> {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            held += event.key
                            clock.skip()
                        }
                        KeyEventType.KeyUp -> held -= event.key
                    }
                    true
                }
                event.key in held -> {
                    if (event.type == KeyEventType.KeyUp) held -= event.key
                    true
                }
                else -> false
            }
        },
    ) {
        if (ready) ReadyHome(vm, navigator, focusedApp, minutes, entrance.takeIf { entering })
        if (starting) {
            // Until the home is drawn nothing else holds the focus, and a key needs a focused place to arrive at.
            StartScreen(clock, Modifier.focusRequester(startFocus).focusable(enabled = !ready))
            if (!ready) LaunchedEffect(Unit) { startFocus.requestFocus() }
        }
    }
}

/** Whether the device's animations are off, for effects run in this context. */
private fun CoroutineContext.motionIsOff() = this[MotionDurationScale]?.scaleFactor == 0f

/**
 * The home with its cards; [minutes] ticks the clock, and the 24-hour setting is read again on
 * every tick. Focus lands where the [navigator] says; the toolbar and the Add card navigate from there, and every
 * focus change goes to [focusedApp].
 */
@Composable
private fun ReadyHome(
    vm: HomeViewModel,
    navigator: LauncherNavigator,
    focusedApp: FocusedApp,
    minutes: Flow<ZonedDateTime>,
    entrance: Entrance?,
) {
    val cards by vm.cards.collectAsStateWithLifecycle()
    val clock by vm.clock.collectAsStateWithLifecycle()
    val look by vm.look.collectAsStateWithLifecycle()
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
        actions = remember(vm, navigator, focusedApp) {
            HomeActions(
                launch = vm::launch,
                add = { navigator.navigate(Screen.AddToHome, HomeFocus.AddCard) },
                allApps = { navigator.navigate(Screen.AllApps, focusedApp.rowFocus()) },
                settings = { navigator.navigate(Screen.Settings(SettingsSection.HOME), focusedApp.rowFocus()) },
                move = vm::move,
                remove = vm::remove,
                appInfo = vm::openAppInfo,
                resize = vm::resize,
            )
        },
        onFocusChanged = { card, centre -> focusedApp.set(FocusedAppState(card?.packageName, card?.brand, centre)) },
        look = look,
        updateAvailable = updateAvailable,
        entrance = entrance,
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
