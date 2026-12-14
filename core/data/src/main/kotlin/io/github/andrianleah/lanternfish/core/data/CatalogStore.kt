package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.apps.AppCatalog
import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import io.github.andrianleah.lanternfish.core.data.di.IconDispatcher
import io.github.andrianleah.lanternfish.core.data.di.OwnPackage
import io.github.andrianleah.lanternfish.core.settings.AllAppsOrder
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Left out of every grid: Lanternfish's own icon pack opens from Icons, not as an app. */
private val HIDDEN_PACKAGES = setOf(LauncherSettings.DEFAULT_ICON_PACK)

/** The sorted apps with the settings and language they were built for. */
private data class Built(val apps: List<AppEntry>, val settings: LauncherSettings, val locale: Locale)

/** An app in the grids of All apps and Add to home. */
data class CatalogApp(val packageName: String, val label: String, val icon: IconSource, val onHome: Boolean)

/**
 * The installed apps with their icons: the catalogue of the app grids, held for the whole process in [apps], and the
 * icons the home row shares. The icons are kept per app, resolved on [iconDispatcher] and resolved again when the
 * system says a package changed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class CatalogStore @Inject constructor(
    private val settingsStore: SettingsStore,
    private val installedApps: InstalledApps,
    private val appIcons: AppIcons,
    private val usage: UsageStatsSource,
    @OwnPackage private val ownPackage: String,
    @ApplicationScope scope: CoroutineScope,
    @IconDispatcher iconDispatcher: CoroutineDispatcher = serialIconDispatcher(),
) {
    private val icons = IconCache(iconDispatcher) { app, settings, locale -> appIcons.source(app, settings, locale) }

    private val _iconChanges = MutableStateFlow(0)

    /**
     * Bumped when a package changes, so that its icon is resolved again and the icon packs are asked again, even if
     * the app list stays equal.
     */
    internal val iconChanges: StateFlow<Int> = _iconChanges.asStateFlow()

    /** Bumped to read the last-used times again. */
    private val usageReads = MutableStateFlow(0)

    /** The launchable apps once loaded: never empty then, since the launcher lists itself. */
    private val installed: Flow<List<AppEntry>> = installedApps.apps.filter { it.isNotEmpty() }

    /**
     * (package, label) of the installed icon packs, asked again whenever the installed apps or any package change: a
     * pack has no launcher activity, so only its package event says it was installed or removed.
     */
    val iconPacks: Flow<List<Pair<String, String>>> = combine(installed, iconChanges) { _, _ -> }
        .mapLatest { withContext(Dispatchers.IO) { appIcons.installedPacks() } }

    /** Set once the home has its first value: the catalogue waits for it, so at a cold start the home comes first. */
    private val homeLoaded = MutableStateFlow(false)

    /**
     * The catalogue, held for the whole process so that a grid opens full: null until it is first built. It starts
     * once the home has its first value, and every screen reads this one pipeline.
     */
    val apps: StateFlow<List<CatalogApp>?> =
        flow {
            homeLoaded.first { it }
            emitAll(catalog())
        }.stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch {
            // An updated app or icon pack may draw new icons: what is kept for it is dropped and resolved again. For
            // the pack in use, that is its index and marker and every app's icon, so that all of them redraw.
            installedApps.packageEvents.collect { event ->
                appIcons.forget(event.packageName)
                icons.forget(event.packageName)
                _iconChanges.update { it + 1 }
            }
        }
    }

    /** Starts [apps]: the home store calls it once the home has its first value. */
    internal fun onHomeLoaded() {
        homeLoaded.value = true
    }

    /**
     * The apps of All apps in the chosen order, with their icons and whether each is on the home. In the Recenti
     * order the last-used times are read when the catalogue starts and again on each [refreshUsage]; the alphabetical
     * order never reads them. Each collection builds its own pipeline: the app holds one, in [apps].
     */
    internal fun catalog(): Flow<List<CatalogApp>> =
        combine(
            settingsStore.settings,
            installed,
            installedApps.homeActivityPackages,
            lastUsed(),
            // A package change or a new device language builds the list again, even from equal apps.
            combine(iconChanges, installedApps.locale) { _, locale -> locale },
        ) { s, apps, homes, used, locale ->
            val recent = s.allAppsOrder == AllAppsOrder.RECENT
            // The order has just become Recenti and the times are not read yet: no list is built on an empty map.
            if (recent && used == null) return@combine null
            val visible = AppCatalog.visible(apps, ownPackage, homes, s.showSystemApps, HIDDEN_PACKAGES, locale)
            Built(if (recent) AppCatalog.byRecent(visible, used.orEmpty(), locale) else visible, s, locale)
        }
            .filterNotNull()
            .mapLatest { (apps, s, locale) ->
                val iconMap = icons.forApps(apps, s, locale)
                val onHome = s.homeApps.toSet()
                apps.map { app ->
                    CatalogApp(app.packageName, app.label, iconMap.getValue(app.packageName), app.packageName in onHome)
                }
            }

    /**
     * The last-used times while the order is Recenti, read again on each [refreshUsage]; null otherwise, and in the
     * moment after the order switches to Recenti, before the first read.
     */
    private fun lastUsed(): Flow<Map<String, Long>?> =
        settingsStore.settings
            .map { it.allAppsOrder == AllAppsOrder.RECENT }
            .distinctUntilChanged()
            .flatMapLatest { recent ->
                if (recent) usageReads.mapLatest { usage.lastUsed() } else flowOf(null)
            }

    /** Reads the last-used times again, for the Recenti order: an app just used comes first. */
    fun refreshUsage() {
        usageReads.update { it + 1 }
    }

    /** [apps]' icons with the icon [settings], from the icons kept for the catalogue. */
    internal suspend fun icons(apps: List<AppEntry>, settings: LauncherSettings): Map<String, IconSource> =
        icons.forApps(apps, settings, installedApps.locale.value)
}
