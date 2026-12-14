package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/** A package the system added, changed, replaced or removed; [uninstalled] when it is gone for good, not updated. */
data class PackageEvent(val packageName: String, val uninstalled: Boolean)

/**
 * Every launchable app, unfiltered; filtering is AppCatalog's job. An app can be missing from [apps] for a while
 * without being uninstalled (its storage not mounted yet, the app disabled): only [packageEvents] says it is gone.
 */
interface InstalledApps {
    val apps: StateFlow<List<AppEntry>>

    /** The packages with a home activity: they never show in the app grids. */
    val homeActivityPackages: StateFlow<Set<String>>

    val packageEvents: Flow<PackageEvent>

    /**
     * The device's language, as the labels and their A to Z order depend on it: a new value when it changes, even if
     * [apps] stays equal.
     */
    val locale: StateFlow<Locale>

    /** Lists the apps again. */
    fun refresh()
}
