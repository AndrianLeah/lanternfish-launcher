package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.apps.HomeList
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** The installed home apps in order, with their icons and the settings they were built with. */
class HomeApps(val apps: List<AppEntry>, val icons: Map<String, IconSource>, val settings: LauncherSettings)

/**
 * The home list: the stored order of the home apps, shown with the installed ones. Only an uninstall takes an app
 * off the list; one missing for a while is hidden and kept in its place.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class HomeAppsStore @Inject constructor(
    private val settingsStore: SettingsStore,
    installedApps: InstalledApps,
    private val catalog: CatalogStore,
    @ApplicationScope private val scope: CoroutineScope,
) {
    /**
     * The installed home apps in order with their icons; null until settings and apps have loaded. A stored app
     * that is not installed now is left out but stays stored: it may only be missing for a while.
     */
    val homeApps: StateFlow<HomeApps?> =
        combine(
            settingsStore.settings,
            // The launchable apps once loaded: never empty then, since the launcher lists itself.
            installedApps.apps.filter { it.isNotEmpty() },
            catalog.iconChanges,
        ) { s, apps, _ -> s to apps }
            .mapLatest { (s, apps) ->
                val byPackage = apps.distinctBy { it.packageName }.associateBy { it.packageName }
                val entries = s.homeApps.mapNotNull { byPackage[it] }
                HomeApps(entries, catalog.icons(entries, s), s)
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        // The catalogue starts after the home's first value: at a cold start the home's icons resolve first.
        scope.launch {
            homeApps.first { it != null }
            catalog.onHomeLoaded()
        }
        scope.launch {
            installedApps.packageEvents.filter { it.uninstalled }.collect { event ->
                settingsStore.update { it.copy(homeApps = HomeList.remove(it.homeApps, event.packageName), tileSizes = it.tileSizes - event.packageName) }
            }
        }
    }

    fun add(pkg: String) = edit { HomeList.add(it, pkg) }

    fun remove(pkg: String) {
        scope.launch { settingsStore.update { it.copy(homeApps = HomeList.remove(it.homeApps, pkg), tileSizes = it.tileSizes - pkg) } }
    }

    /** The size of [pkg]'s tile on the board, kept until the app leaves the home. */
    fun resize(pkg: String, size: TileSize) {
        scope.launch { settingsStore.update { it.copy(tileSizes = it.tileSizes + (pkg to size)) } }
    }

    /**
     * [from] and [to] are indices in the row as shown, which holds only installed apps; stored apps missing from it
     * keep their slots.
     */
    fun moveShown(from: Int, to: Int) {
        val shown = homeApps.value?.apps?.mapTo(HashSet()) { it.packageName } ?: return
        edit { HomeList.moveShown(it, shown, from, to) }
    }

    private fun edit(transform: (List<String>) -> List<String>) {
        scope.launch { settingsStore.update { it.copy(homeApps = transform(it.homeApps)) } }
    }
}
