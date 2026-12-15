package io.github.andrianleah.lanternfish.feature.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import javax.inject.Inject

/** All apps and Add to home, as the shell shows them for [Screen.AllApps] and [Screen.AddToHome]. */
internal class AppsEntry @Inject constructor(
    private val navigator: LauncherNavigator,
) : FeatureEntry {
    override fun handles(screen: Screen): Boolean = screen == Screen.AllApps || screen == Screen.AddToHome

    @Composable
    override fun Content(screen: Screen) {
        AppsRoute(screen, hiltViewModel(), navigator)
    }
}

/**
 * The grid for [screen] over [vm]. Back from All apps lands on the home's All apps button; from Add to
 * home, on the card added last, or on the Add card when none was.
 */
@Composable
internal fun AppsRoute(screen: Screen, vm: AppsViewModel, navigator: LauncherNavigator) {
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    when (screen) {
        Screen.AllApps -> AllAppsScreen(
            items = catalog,
            onLaunch = vm::launch,
            onAddToHome = vm::addToHome,
            onRemoveFromHome = vm::removeFromHome,
            onAppInfo = vm::openAppInfo,
            onUninstall = vm::uninstall,
            onBack = { navigator.navigate(Screen.Home, HomeFocus.AllAppsButton) },
        )
        Screen.AddToHome -> AddToHomeScreen(
            items = remember(catalog) { catalog.filter { !it.onHome } },
            onAdd = vm::addToHome,
            onBack = { last -> navigator.navigate(Screen.Home, last?.let { HomeFocus.Card(it) } ?: HomeFocus.AddCard) },
            allOnHome = catalog.isNotEmpty() && catalog.all { it.onHome },
        )
        else -> Unit
    }
}
