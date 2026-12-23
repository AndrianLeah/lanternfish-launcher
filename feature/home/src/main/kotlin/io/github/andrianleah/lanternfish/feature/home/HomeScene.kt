package io.github.andrianleah.lanternfish.feature.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.overBackground

/** What every style of the home draws: the apps as [shown] now, the time and the date as text, and the launcher's own. */
internal class HomeScene(
    val state: HomeState,
    val shown: List<HomeCard>,
    val time: String,
    val date: String,
    val h24: Boolean,
    val actions: HomeActions,
    val updateAvailable: Boolean,
    val entrance: Entrance?,
) {
    /** Comes in with the home: for what is not an app. */
    val frame: Modifier get() = entrance?.frame() ?: Modifier
}

/** A line of help on the home. */
@Composable
internal fun HomeHint(@StringRes text: Int, top: Dp, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall.overBackground(),
        color = ComponentColors.ToolbarIcon,
        modifier = modifier.padding(start = HomeMargin + HomeScreenTokens.HintIndent, top = top).widthIn(max = HomeScreenTokens.HintMaxWidth),
    )
}
