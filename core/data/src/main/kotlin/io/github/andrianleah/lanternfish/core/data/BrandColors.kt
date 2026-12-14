package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** The brand colour of each home app, from its banner or icon; loaded one app at a time as the home changes. */
@Singleton
class BrandColors @Inject constructor(
    homeAppsStore: HomeAppsStore,
    private val appIcons: AppIcons,
    @ApplicationScope scope: CoroutineScope,
) {
    private val _brands = MutableStateFlow<Map<String, Argb?>>(emptyMap())

    /** Package to brand; null for an app with neither banner nor icon colour. An app not loaded yet is missing. */
    val brands: StateFlow<Map<String, Argb?>> = _brands.asStateFlow()

    init {
        scope.launch { homeAppsStore.homeApps.filterNotNull().collectLatest { load(it.apps) } }
    }

    private suspend fun load(apps: List<AppEntry>) {
        for (app in apps) {
            // A broken drawable makes brand() throw: that app keeps the neutral colours.
            val brand = runCatching { appIcons.brand(app) }.getOrNull()
            currentCoroutineContext().ensureActive()
            val known = _brands.value
            if (app.packageName !in known || known[app.packageName] != brand) {
                _brands.update { it + (app.packageName to brand) }
            }
        }
    }
}
