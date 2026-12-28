package io.github.andrianleah.lanternfish.feature.report

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import io.github.andrianleah.lanternfish.designsystem.components.WayOutRow

/**
 * The home crashed as it opened, more than once in a row: opened by itself again it would lock its owner out of the TV. So
 * they choose, [onAgain] or a way around it, by [onSettings] of the launcher or [onDeviceSettings]. [onShown] when it is on
 * the screen.
 */
@Composable
internal fun KeepsClosingPage(onShown: () -> Unit, onAgain: () -> Unit, onSettings: () -> Unit, onDeviceSettings: () -> Unit) {
    val again = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        again.requestFocus()
        withFrameNanos { } // The next frame: the one with the page has been drawn.
        onShown()
    }
    BackHandler { }
    PageColumns {
        Words(stringResource(R.string.closing_title)) { Note(stringResource(R.string.closing_note)) }
        RowGroup {
            row { Choice(R.string.closing_again, R.string.closing_again_note, DsR.drawable.ic_set_ui_refresh, onAgain, Modifier.focusRequester(again)) }
            row { Choice(R.string.closing_settings, R.string.closing_settings_note, DsR.drawable.ic_set_ui_settings, onSettings) }
            row { Choice(R.string.closing_device, R.string.closing_device_note, DsR.drawable.ic_set_ui_tv, onDeviceSettings) }
        }
    }
}

@Composable
private fun Choice(@StringRes label: Int, @StringRes about: Int, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier) =
    WayOutRow(stringResource(label), stringResource(about), ImageVector.vectorResource(icon), onClick, modifier)
