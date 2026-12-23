package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.components.BlockAdd
import io.github.andrianleah.lanternfish.designsystem.components.BlockCard
import io.github.andrianleah.lanternfish.designsystem.components.Clock

/** The blocks: the clock over a row of cards, each in its app's colour, on whatever background the user chose. */
@Composable
internal fun HomeScene.BlocksHome() {
    Box(Modifier.fillMaxSize()) {
        Clock(time, date, frame.padding(start = HomeMargin, top = HomeScreenTokens.ClockTop))
        HomeToolbar(frame.align(Alignment.TopEnd).padding(top = HomeScreenTokens.ToolbarTop, end = HomeMargin))
        if (shown.isEmpty()) HomeHint(R.string.home_empty_hint, top = HomeScreenTokens.EmptyHintTop)
        val text = rememberLocalizedText()
        HomeRow(
            state = state,
            shown = shown,
            look = RowLook.Blocks,
            entrance = entrance,
            add = { BlockAdd(stringResource(R.string.home_add_card), actions.add, it) },
        ) { card, modifier ->
            val key = card.packageName
            BlockCard(
                name = card.label,
                lastUsed = card.lastUsed?.let { used -> text.lastUsed(used, h24).replaceFirstChar { it.titlecase(text.locale) } },
                icon = card.icon,
                scheme = card.tones,
                open = state.open == key,
                moving = state.move?.packageName == key,
                onClick = { actions.launch(key) },
                onLongClick = { state.openMenu(key) },
                shapeKey = key,
                modifier = modifier,
            )
        }
        if (state.move != null) HomeHint(R.string.home_move_hint, top = HomeScreenTokens.MoveHintTop)
    }
}
