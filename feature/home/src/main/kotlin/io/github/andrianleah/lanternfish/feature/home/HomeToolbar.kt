package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.designsystem.components.ToolbarEnd
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.designsystem.components.Toolbar
import io.github.andrianleah.lanternfish.designsystem.components.ToolbarItem
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/**
 * The home's toolbar, All apps and Settings: focus enters on the item focused last and leaves only by ↓. With an
 * [updateAvailable], Settings has a dot.
 */
@Composable
internal fun HomeToolbar(
    state: HomeState,
    onAllApps: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    updateAvailable: Boolean = false,
) {
    Toolbar(
        modifier
            .onFocusChanged { if (it.hasFocus) state.area = Area.TOOLBAR }
            .focusProperties {
                onEnter = { if (requestedFocusDirection in DpadDirections) state.lastToolbar.requestFocus() }
                onExit = {
                    val direction = requestedFocusDirection
                    if (direction in DpadDirections && direction != FocusDirection.Down) cancelFocusChange()
                }
            }
            .focusGroup(),
    ) {
        ToolbarItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_apps),
            label = stringResource(R.string.home_all_apps),
            onClick = onAllApps,
            end = ToolbarEnd.START,
            modifier = Modifier
                .focusRequester(state.allApps)
                .onFocusChanged { if (it.isFocused) state.lastToolbar = state.allApps }
                .testTag(HomeTags.ALL_APPS),
        )
        ToolbarItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_settings),
            label = stringResource(R.string.home_settings),
            onClick = onSettings,
            end = ToolbarEnd.END,
            modifier = Modifier
                .focusRequester(state.settings)
                .onFocusChanged { if (it.isFocused) state.lastToolbar = state.settings }
                .testTag(HomeTags.SETTINGS),
            dot = updateAvailable,
        )
    }
}
