package io.github.andrianleah.lanternfish.feature.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.CatalogApp
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The state of All apps and Add to home: the app catalogue, and what the grids do with an app. The
 * catalogue is the app-wide one of [CatalogStore]; the shell refreshes its last-used order on every resume.
 */
@HiltViewModel
class AppsViewModel @Inject constructor(
    catalogStore: CatalogStore,
    private val homeAppsStore: HomeAppsStore,
    private val appActions: AppActions,
) : ViewModel() {
    /** The catalogue the app holds, from its current value: a grid opens full, with a tile to focus. */
    val catalog: StateFlow<List<CatalogApp>> = catalogStore.apps
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, catalogStore.apps.value.orEmpty())

    fun addToHome(pkg: String) = homeAppsStore.add(pkg)

    fun removeFromHome(pkg: String) = homeAppsStore.remove(pkg)

    fun launch(pkg: String) {
        appActions.launch(pkg)
    }

    fun openAppInfo(pkg: String) = appActions.openAppInfo(pkg)

    fun uninstall(pkg: String) = appActions.uninstall(pkg)
}
