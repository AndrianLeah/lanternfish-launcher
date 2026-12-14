package io.github.andrianleah.lanternfish.feature.apps

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.andrianleah.lanternfish.core.data.CatalogApp
import io.github.andrianleah.lanternfish.core.ui.FocusTrappedMenu
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.MenuItem

/** All apps: every launchable app; a long press on OK opens its menu. */
@Composable
fun AllAppsScreen(
    items: List<CatalogApp>,
    onLaunch: (String) -> Unit,
    onAddToHome: (String) -> Unit,
    onRemoveFromHome: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onBack: () -> Unit,
) {
    AppGrid(
        title = stringResource(R.string.apps_title),
        subtitle = pluralStringResource(R.plurals.apps_count, items.size, items.size),
        items = items,
        onClick = { onLaunch(it.packageName) },
        onBack = onBack,
        menu = { item, dismiss ->
            AllAppsMenu(
                item = item,
                onToggleHome = { if (item.onHome) onRemoveFromHome(item.packageName) else onAddToHome(item.packageName) },
                onInfo = { onAppInfo(item.packageName) },
                onUninstall = { onUninstall(item.packageName) },
                dismiss = dismiss,
            )
        },
    )
}

/** Add to home or Remove from home, App info, Uninstall; focus stays inside it, wrapping at its ends. */
@Composable
private fun AllAppsMenu(
    item: CatalogApp,
    onToggleHome: () -> Unit,
    onInfo: () -> Unit,
    onUninstall: () -> Unit,
    dismiss: () -> Unit,
) {
    FocusTrappedMenu(item.label, item.icon, itemCount = 3, modifier = Modifier.testTag(AppsTags.MENU)) { focus ->
        MenuItem(
            icon = ImageVector.vectorResource(if (item.onHome) DsR.drawable.ic_set_ui_remove else DsR.drawable.ic_set_ui_star),
            label = stringResource(if (item.onHome) R.string.apps_menu_remove else R.string.apps_menu_add),
            onClick = {
                dismiss()
                onToggleHome()
            },
            modifier = focus.item(0).testTag(if (item.onHome) AppsTags.MENU_REMOVE else AppsTags.MENU_ADD),
        )
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_info),
            label = stringResource(R.string.apps_menu_info),
            onClick = {
                dismiss()
                onInfo()
            },
            modifier = focus.item(1).testTag(AppsTags.MENU_INFO),
        )
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_trash),
            label = stringResource(R.string.apps_menu_uninstall),
            onClick = {
                dismiss()
                onUninstall()
            },
            modifier = focus.item(2).testTag(AppsTags.MENU_UNINSTALL),
        )
    }
}
