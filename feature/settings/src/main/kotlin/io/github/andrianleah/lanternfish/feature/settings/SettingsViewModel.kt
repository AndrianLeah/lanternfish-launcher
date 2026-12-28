package io.github.andrianleah.lanternfish.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.andrianleah.lanternfish.core.data.UsageStatsSource
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.CatalogApp
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.IconPack
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.DeviceInfo
import io.github.andrianleah.lanternfish.core.data.HomeApps
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.report.Report
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.core.icons.IconSource
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PREVIEW_ICONS = 10

/** The state of the settings, over core data's stores; the Screensaver section's is [ScreensaverSettingsViewModel]'s. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    currentSettings: CurrentSettings,
    homeAppsStore: HomeAppsStore,
    catalogStore: CatalogStore,
    private val appActions: AppActions,
    private val deviceInfo: DeviceInfo,
    private val usage: UsageStatsSource,
    /** The launcher's updates, which outlive this screen. */
    val updates: LauncherUpdates,
    reports: Reports,
) : ViewModel() {
    /** The last crash, for About. */
    val lastCrash: StateFlow<Report?> = reports.last

    /** The stored settings, already loaded when the screen first draws. */
    val settings: StateFlow<LauncherSettings> = currentSettings.settings

    private val homeApps: StateFlow<HomeApps?> = homeAppsStore.homeApps

    /** How many apps the home shows, for the Home section. */
    val homeCount: StateFlow<Int> = homeApps
        .filterNotNull()
        .map { it.apps.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** The catalogue the app holds, once built. */
    private val catalog: Flow<List<CatalogApp>> = catalogStore.apps.filterNotNull()

    /** The installed icon packs, asked again whenever a package changes. */
    val iconPacks: StateFlow<List<IconPack>> = catalogStore.iconPacks
        .stateIn(viewModelScope, WhileShown, emptyList())

    /** About: the launcher, the device and how many apps All apps lists; null until the first read. */
    val about: StateFlow<AboutInfo?> = catalog
        .map { it.size }
        .distinctUntilChanged()
        .mapLatest { count -> deviceInfo.read(count) }
        .stateIn(viewModelScope, WhileShown, null)

    /**
     * The Icons preview: up to ten icons of the home apps, or of the first apps of All apps
     * when the home is empty, resolved off the main thread with the current settings.
     */
    val iconPreview: StateFlow<List<IconSource>> = combine(homeApps.filterNotNull(), catalog) { home, all ->
        if (home.apps.isNotEmpty()) {
            home.apps.take(PREVIEW_ICONS).map { home.icons.getValue(it.packageName) }
        } else {
            all.take(PREVIEW_ICONS).map { it.icon }
        }
    }.stateIn(viewModelScope, WhileShown, emptyList())

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    private val _usageAccess = MutableStateFlow(usage.hasAccess())

    /** Whether the launcher may see when apps were used, for "Last used" and the recent order. */
    val usageAccess: StateFlow<Boolean> = _usageAccess.asStateFlow()

    /** Asks again, on the way back from Android's settings. */
    fun readUsageAccess() {
        _usageAccess.value = usage.hasAccess()
    }

    fun openUsageAccess() = appActions.openUsageAccess()

    fun openAppInfo(packageName: String) = appActions.openAppInfo(packageName)

    fun openSystemSettings() = appActions.openSystemSettings()

    /** Opens Lanternfish Icon Pack's own screen. */
    fun openIconPack() {
        appActions.launch(LauncherSettings.DEFAULT_ICON_PACK)
    }
}

/** While a screen shows it, and a moment longer: coming straight back does not start over. */
private val WhileShown = SharingStarted.WhileSubscribed(5_000)
