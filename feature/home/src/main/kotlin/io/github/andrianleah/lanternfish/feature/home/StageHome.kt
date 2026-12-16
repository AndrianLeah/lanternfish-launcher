package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.components.Chip
import io.github.andrianleah.lanternfish.designsystem.components.DockItem
import io.github.andrianleah.lanternfish.designsystem.components.FittingText
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import io.github.andrianleah.lanternfish.designsystem.components.StageArt
import io.github.andrianleah.lanternfish.designsystem.R as DsR



/** The colours of the stage, moving to the next app's. */
private class StageColours(
    val night: State<Color>,
    val nightShape: State<Color>,
    val solid: State<Color>,
    val ink: State<Color>,
    val title: State<Color>,
    val label: State<Color>,
    val onLabel: State<Color>,
)

@Composable
private fun stageColours(tones: AppColorScheme): StageColours {
    @Composable
    fun fade(to: Color) = animateColorAsState(to, StageHomeTokens.Fade, label = "stage")
    val colors = tones.colors
    return StageColours(
        fade(colors.surface),
        fade(colors.surfaceContainerHigh),
        fade(colors.primary),
        fade(colors.onPrimary),
        fade(colors.onSurface),
        fade(colors.secondaryContainer),
        fade(colors.onSecondaryContainer),
    )
}

/**
 * The stage: the current app takes the whole screen, its name and its shape as large as they go, over a dock of all the
 * apps. With focus in the toolbar the app stays on stage, but its place in the dock closes.
 */
@Composable
internal fun StageHome(
    state: HomeState,
    shown: List<HomeCard>,
    time: String,
    date: String,
    h24: Boolean,
    actions: HomeActions,
    updateAvailable: Boolean,
    entrance: Entrance?,
) {
    val index = shown.indexOfFirst { it.packageName == state.current }.let { if (it < 0 && state.current != ADD_KEY) 0 else it }
    val card = shown.getOrNull(index)
    val colours = stageColours(card?.tones ?: AppColorScheme.Grey)
    val plus = ImageVector.vectorResource(DsR.drawable.ic_set_ui_plus)
    val add = stringResource(R.string.home_add_card)
    val text = rememberLocalizedText()

    Box(Modifier.fillMaxSize()) {
        StageArt(
            icon = card?.icon ?: remember(plus) { IconSource.Glyph(plus) },
            shapeKey = card?.packageName ?: ADD_KEY,
            night = { colours.night.value },
            nightShape = { colours.nightShape.value },
            solid = { colours.solid.value },
            ink = { colours.ink.value },
            modifier = Modifier.fillMaxSize(),
        )
        val frame = entrance?.frame() ?: Modifier
        Row(
            frame.padding(start = HomeMargin + StageHomeTokens.ClockStart, top = StageHomeTokens.ClockTop),
            horizontalArrangement = Arrangement.spacedBy(StageHomeTokens.ClockGap),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(time, style = MaterialTheme.typography.headlineLargeEmphasized, color = colours.title.value)
            val dateStyle = MaterialTheme.typography.bodyMedium
            Text(date, style = dateStyle, color = colours.onLabel.value, modifier = Modifier.padding(bottom = StageHomeTokens.DateBottom))
        }
        val toolbar = frame.align(Alignment.TopEnd).padding(top = HomeScreenTokens.ToolbarTop, end = HomeMargin)
        HomeToolbar(state, actions.allApps, actions.settings, toolbar, updateAvailable)

        StageName(card?.label ?: add, if (index < 0) shown.size else index, colours.title, entrance)

        val under = Modifier.padding(start = HomeMargin + StageHomeTokens.ClockStart, top = StageHomeTokens.DetailTop).then(frame)
        val detail = when {
            state.move != null -> stringResource(R.string.home_move_hint)
            card != null -> card.lastUsed?.let { stringResource(DsR.string.app_card_last_used, text.lastUsed(it, h24)) }
            else -> null
        }
        if (detail != null) {
            Chip(detail, colours.label.value, colours.onLabel.value, under.testTag(HomeTags.STAGE_DETAIL))
        } else if (shown.isEmpty()) {
            val hint = stringResource(R.string.home_empty_hint)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = colours.onLabel.value, modifier = under.width(StageHomeTokens.HintWidth))
        }

        HomeRow(
            state = state,
            shown = shown,
            look = RowLook.Dock,
            entrance = entrance,
            add = {
                DockItem(
                    name = add,
                    icon = remember(plus) { IconSource.Glyph(plus) },
                    container = { colours.label.value },
                    content = { colours.onLabel.value },
                    open = state.open == ADD_KEY,
                    moving = false,
                    onClick = actions.add,
                    shapeKey = ADD_KEY,
                    modifier = it,
                )
            },
        ) { app, modifier ->
            val key = app.packageName
            DockItem(
                name = app.label,
                icon = app.icon,
                container = { colours.label.value },
                content = { colours.onLabel.value },
                open = state.open == key,
                moving = state.move?.packageName == key,
                onClick = { actions.launch(key) },
                onLongClick = { state.openMenu(key) },
                shapeKey = key,
                modifier = modifier,
            )
        }
    }
}

/** The name on stage, its last line always at the same height: the next one comes in from the side its app is on. */
@Composable
private fun StageName(name: String, index: Int, color: State<Color>, entrance: Entrance?) {
    var last by remember { mutableIntStateOf(index) }
    val from = if (index < last) -1 else 1
    LaunchedEffect(index) { last = index }
    AnimatedContent(
        targetState = name,
        transitionSpec = {
            (slideInHorizontally(StageHomeTokens.NameSlide) { from * it / 8 } + fadeIn(StageHomeTokens.NameFadeIn))
                .togetherWith(fadeOut(StageHomeTokens.NameFadeOut))
                .using(null)
        },
        contentAlignment = Alignment.BottomStart,
        label = "name",
        modifier = Modifier
            .fillMaxSize()
            .padding(start = HomeMargin + StageHomeTokens.NameStart, bottom = StageHomeTokens.NameBottom)
            .entering(entrance, 0),
    ) { shown ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
            FittingText(
                shown,
                HeroType.StageName,
                width = StageHomeTokens.NameWidth,
                smallest = StageHomeTokens.NameSmallest.sp,
                color = { color.value },
                modifier = Modifier.testTag(HomeTags.STAGE_NAME),
            )
        }
    }
}
