package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.core.color.Hue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.BrandColors
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.HomeApps
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.UsageStatsSource
import io.github.andrianleah.lanternfish.core.navigation.LauncherLifecycle
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.text.LastUsed
import io.github.andrianleah.lanternfish.core.ui.dayTicker
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * The home: its cards, built from the home list, the brand colours and the last-used times, and what the cards do.
 * Every resume of the launcher, whatever screen shows, reads the last-used times and the clock again. [now] reads
 * the clock.
 */
@HiltViewModel
class HomeViewModel internal constructor(
    private val homeAppsStore: HomeAppsStore,
    brandColors: BrandColors,
    private val usage: UsageStatsSource,
    private val appActions: AppActions,
    currentSettings: CurrentSettings,
    launcherLifecycle: LauncherLifecycle,
    updates: LauncherUpdates,
    startGate: StartGate = StartGate { true },
    private val now: () -> ZonedDateTime,
) : ViewModel() {
    @Inject constructor(
        homeAppsStore: HomeAppsStore,
        brandColors: BrandColors,
        usage: UsageStatsSource,
        appActions: AppActions,
        currentSettings: CurrentSettings,
        launcherLifecycle: LauncherLifecycle,
        updates: LauncherUpdates,
        startGate: StartGate,
    ) : this(
        homeAppsStore, brandColors, usage, appActions, currentSettings, launcherLifecycle, updates, startGate, ZonedDateTime::now,
    )

    /** Whether the start plays its motion: once per boot ([StartGate]); otherwise the name fades over the home. */
    val startMotion: Boolean = startGate.take()

    private val lastUsed = MutableStateFlow<Map<String, Long>>(emptyMap())

    private val _cards = MutableStateFlow<List<HomeCard>>(emptyList())
    val cards: StateFlow<List<HomeCard>> = _cards.asStateFlow()

    private val _ready = MutableStateFlow(false)

    /** False until settings and apps have loaded, so the home never shows itself empty at start. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** The clock's format, for the time above the toolbar: the stored one from the first frame. */
    val clock: StateFlow<ClockFormat> = currentSettings.settings
        .map { it.clock }
        .stateIn(viewModelScope, SharingStarted.Eagerly, currentSettings.settings.value.clock)

    private val _look = MutableStateFlow(HomeLook())

    /** The style of the home and the board's tile sizes: they come with the cards, so a ready home never shows another. */
    val look: StateFlow<HomeLook> = _look.asStateFlow()

    /** Whether a newer launcher is out: the Settings button then has a dot. */
    val updateAvailable: StateFlow<Boolean> = updates.state
        .map { it.release != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, updates.state.value.release != null)

    init {
        viewModelScope.launch {
            // The day ticks too: "today" becomes "yesterday" at midnight, or on the first resume after it, as the day
            // ticker waits out deep sleep, even when nothing else changes.
            combine(
                homeAppsStore.homeApps.filterNotNull(),
                lastUsed,
                brandColors.brands,
                dayTicker(now),
                launcherLifecycle.resumes,
            ) { home, used, brands, _, _ ->
                HomeLook(home.settings.homeStyle, home.settings.tileSizes) to cards(home, used, brands)
            }.collect { (look, cards) ->
                // These first: a home shown as ready must never see the empty list.
                _look.value = look
                _cards.value = cards
                _ready.value = true
            }
        }
        // The last-used times now, then again after each resume: an app used meanwhile shows it.
        viewModelScope.launch { launcherLifecycle.resumes.collect { lastUsed.value = usage.lastUsed() } }
    }

    fun launch(pkg: String) {
        appActions.launch(pkg)
    }

    /** [from] and [to] are indices in the row as shown, as the home store's moveShown takes them. */
    fun move(from: Int, to: Int) = homeAppsStore.moveShown(from, to)

    fun remove(pkg: String) = homeAppsStore.remove(pkg)

    /** Gives [pkg]'s tile on the board the [size]. */
    fun resize(pkg: String, size: TileSize) = homeAppsStore.resize(pkg, size)

    fun openAppInfo(pkg: String) = appActions.openAppInfo(pkg)

    private fun cards(home: HomeApps, used: Map<String, Long>, brands: Map<String, Argb?>): List<HomeCard> {
        val now = now()
        val s = home.settings
        return home.apps.map { app ->
            val brand = brands[app.packageName]
            HomeCard(
                packageName = app.packageName,
                label = app.label,
                icon = home.icons.getValue(app.packageName),
                tones = brand?.let { AppColorScheme(Hue.of(it)) } ?: AppColorScheme.Grey,
                brand = brand,
                lastUsed = used[app.packageName]
                    ?.takeIf { s.showLastUsed }
                    ?.let { LastUsed.of(Instant.ofEpochMilli(it), now) },
            )
        }
    }
}
