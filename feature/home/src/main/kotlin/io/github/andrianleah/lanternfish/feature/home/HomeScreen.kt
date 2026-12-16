package io.github.andrianleah.lanternfish.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.components.BlockAdd
import io.github.andrianleah.lanternfish.designsystem.components.BlockCard
import io.github.andrianleah.lanternfish.designsystem.components.Clock
import io.github.andrianleah.lanternfish.designsystem.overBackground
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/** How the home looks: its [style], and the [sizes] the user gave to the board's tiles. */
data class HomeLook(val style: HomeStyle = HomeStyle.STAGE, val sizes: Map<String, TileSize> = emptyMap())

/** What the home's apps and buttons do. */
internal class HomeActions(
    val launch: (String) -> Unit,
    val add: () -> Unit,
    val allApps: () -> Unit,
    val settings: () -> Unit,
    val move: (from: Int, to: Int) -> Unit,
    val remove: (String) -> Unit,
    val appInfo: (String) -> Unit,
    val resize: (String, TileSize) -> Unit,
)

/**
 * The home in its [look]: the clock, the launcher's own buttons and the home apps closed by the Add tile. The focused
 * app is open; with focus on the launcher's buttons every app is at rest. With an [entrance], the home comes in.
 * [onFocusChanged] reports the current card (null for the Add card) with its centre in root pixels, when it changes and
 * while that centre moves.
 */
@Composable
internal fun HomeScreen(
    cards: List<HomeCard>,
    time: String,
    date: String,
    h24: Boolean,
    initialFocus: HomeFocus,
    homeSignal: Int,
    actions: HomeActions,
    onFocusChanged: (HomeCard?, centre: Offset?) -> Unit,
    look: HomeLook = HomeLook(),
    updateAvailable: Boolean = false,
    entrance: Entrance? = null,
) {
    val keys = cards.map { it.packageName }
    val state = rememberHomeState(initialFocus, homeSignal, keys)
    state.board = look.style == HomeStyle.BOARD
    val byKey = cards.associateBy { it.packageName }
    val shown = state.order(keys).mapNotNull { byKey[it] }
    val shownKeys by rememberUpdatedState(shown.map { it.packageName })
    val latestCards by rememberUpdatedState(cards)
    val report by rememberUpdatedState(onFocusChanged)

    LaunchedEffect(state.focusAsk) {
        val target = state.focusAsk?.target ?: return@LaunchedEffect
        state.moveFocusTo(target, shownKeys)
    }

    LaunchedEffect(homeSignal) { state.onHomeSignal(homeSignal) }

    // Read as the new list is composed, before a card that left takes its focus with it.
    val was = remember(keys) { Snapshot.withoutReadObservation { state.place() } }
    LaunchedEffect(keys) { state.onKeysChanged(keys, was) }

    LaunchedEffect(Unit) {
        snapshotFlow { state.reported(latestCards) }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { report(it.card, it.centre) }
    }

    val moveOrder = state.move?.order
    LaunchedEffect(moveOrder) {
        if (moveOrder == null) return@LaunchedEffect
        state.bringMovingCardIntoView()
    }

    // Back ends Move, keeping the order as it was; with no Move it is left to the shell.
    BackHandler(enabled = state.move != null) { state.endMove() }

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { state.onKey(it, actions.move) },
    ) {
        when (look.style) {
            HomeStyle.BLOCKS -> BlocksHome(state, shown, time, date, h24, actions, updateAvailable, entrance)
            HomeStyle.STAGE -> StageHome(state, shown, time, date, h24, actions, updateAvailable, entrance)
            HomeStyle.BOARD -> BoardHome(state, shown, look.sizes, time, date, actions, updateAvailable, entrance)
        }

        val menuCard = state.menuFor?.let { byKey[it] }
        val anchor = state.menuFor?.let { state.bounds[it] }
        if (menuCard != null && anchor != null) {
            val key = menuCard.packageName
            val size = if (look.style == HomeStyle.BOARD) shownKeys.indexOf(key).let { look.plan(shownKeys).sizes.getOrNull(it) } else null
            HomeMenuOverlay(anchor) {
                HomeMenu(
                    card = menuCard,
                    onMove = {
                        state.closeMenu(key)
                        state.startMove(key, shownKeys)
                    },
                    onRemove = {
                        state.closeMenuToRemove(key, shownKeys)
                        actions.remove(key)
                    },
                    onInfo = {
                        state.closeMenu(key)
                        actions.appInfo(key)
                    },
                    onDismiss = { state.closeMenu(key) },
                    size = size,
                    onSize = { actions.resize(key, it) },
                    modifier = Modifier
                        .testTag(HomeTags.MENU)
                        .onFocusChanged { if (it.hasFocus) state.area = Area.MENU },
                )
            }
        }
    }
}

/** The blocks: the clock over a row of cards, each in its app's colour, on whatever background the user chose. */
@Composable
private fun BlocksHome(
    state: HomeState,
    shown: List<HomeCard>,
    time: String,
    date: String,
    h24: Boolean,
    actions: HomeActions,
    updateAvailable: Boolean,
    entrance: Entrance?,
) {
    Box(Modifier.fillMaxSize()) {
        val frame = entrance?.frame() ?: Modifier
        Clock(time, date, frame.padding(start = HomeMargin, top = HomeScreenTokens.ClockTop))
        val toolbar = frame.align(Alignment.TopEnd).padding(top = HomeScreenTokens.ToolbarTop, end = HomeMargin)
        HomeToolbar(state, actions.allApps, actions.settings, toolbar, updateAvailable)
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

/** A line of help on the home. */
@Composable
internal fun HomeHint(text: Int, top: Dp, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall.overBackground(),
        color = ComponentColors.ToolbarIcon,
        modifier = modifier.padding(start = HomeMargin + HomeScreenTokens.HintIndent, top = top).widthIn(max = HomeScreenTokens.HintMaxWidth),
    )
}
