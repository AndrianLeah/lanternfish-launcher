package io.github.andrianleah.lanternfish.feature.home

import android.os.Build
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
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
import io.github.andrianleah.lanternfish.designsystem.components.StartTimeline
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
 * The home over [vm], under the start screen until it is drawn and revealed: Confluenza's beams form the fish, which
 * swims until the home has drawn its first frame and opens it. On the way back from another screen the cards are
 * there from the first frame, and so is the home.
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
        val hold = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) StartTimeline.STARTING_WINDOW_MILLIS else 0f
        StartClock(loaded = ready, still = effects.coroutineContext.motionIsOff(), holdMillis = hold)
    }
    // Tells the system when the start is over: the log then says how long it took ("Fully drawn").
    ReportDrawnWhen { clock.revealed }
    LaunchedEffect(clock) {
        clock.still = coroutineContext.motionIsOff()
        // Until the home is drawn the fish swims on, for as long as that takes.
        val frame: (Long) -> Unit = clock::onFrame
        while (clock.waiting) withInfiniteAnimationFrameNanos(frame)
    }
    LaunchedEffect(ready) {
        if (!ready || clock.revealed) return@LaunchedEffect
        // The home's first frame is the heaviest: the reveal waits until it has been drawn, or it would jump.
        var drawnAt = 0L
        repeat(2) { drawnAt = withFrameNanos { it } }
        clock.onHomeDrawn(drawnAt)
        // From then on the start has an end: the reveal, then the home's entrance.
        val frame: (Long) -> Unit = clock::onFrame
        while (clock.running) withFrameNanos(frame)
    }
    val starting by remember { derivedStateOf { clock.showsStart } }
    val entering by remember { derivedStateOf { clock.entering } }
    val entrance = remember { Entrance { clock.entranceSeconds } }
    val motion = remember { { clock.motion } }
    val opening = remember { { clock.opening } }
    Box(Modifier.fillMaxSize()) {
        if (ready) ReadyHome(vm, navigator, focusedApp, minutes, entrance.takeIf { entering })
        if (starting) StartScreen(motion = motion, opening = opening)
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
