package io.github.andrianleah.lanternfish.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.settings.HomeLayout
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.components.Clock
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/**
 * The home: clock, toolbar and the home apps closed by the Add card, as a row of cards or, with [layout] GRID, a grid
 * of [columns] tiles two rows tall. The current card stays open while focus is in the toolbar or in the card's menu. [onFocusChanged] reports
 * the current card (null for the Add card) with its centre in root pixels, when it changes and
 * while that centre moves.
 */
@Composable
fun HomeScreen(
    cards: List<HomeCard>,
    time: String,
    date: String,
    h24: Boolean,
    initialFocus: HomeFocus,
    homeSignal: Int,
    onLaunch: (String) -> Unit,
    onAdd: () -> Unit,
    onAllApps: () -> Unit,
    onSettings: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onFocusChanged: (HomeCard?, centre: Offset?) -> Unit,
    layout: HomeLayout = HomeLayout.ROW,
    columns: Int = 6,
    updateAvailable: Boolean = false,
) {
    val keys = cards.map { it.packageName }
    val state = rememberHomeState(initialFocus, homeSignal, keys)
    val grid = layout == HomeLayout.GRID
    state.columns = if (grid) columns else 0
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
            .onPreviewKeyEvent { state.onKey(it, onMove) },
    ) {
        Clock(time, date, Modifier.padding(start = 116.dp, top = 84.dp))

        HomeToolbar(
            state = state,
            onAllApps = onAllApps,
            onSettings = onSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 96.dp, end = 116.dp),
            updateAvailable = updateAvailable,
        )

        if (cards.isEmpty()) {
            Text(
                text = stringResource(R.string.home_empty_hint),
                style = LauncherType.Secondary,
                color = LauncherColors.ContentSecondary,
                modifier = Modifier.padding(start = Dimens.Margin, top = if (grid) GridTop - 52.dp else 500.dp),
            )
        }

        if (grid) HomeGrid(state, shown, columns, onLaunch, onAdd) else HomeRow(state, shown, h24, onLaunch, onAdd)

        if (state.move != null) {
            Text(
                text = stringResource(if (grid) R.string.home_move_hint_grid else R.string.home_move_hint),
                style = LauncherType.Secondary,
                color = LauncherColors.ContentSecondary,
                modifier = Modifier.padding(start = Dimens.Margin, top = 970.dp),
            )
        }

        val menuCard = state.menuFor?.let { byKey[it] }
        val anchor = state.menuFor?.let { state.bounds[it] }
        if (menuCard != null && anchor != null) {
            val key = menuCard.packageName
            HomeMenuOverlay(anchor) {
                HomeMenu(
                    card = menuCard,
                    onMove = {
                        state.closeMenu(key)
                        state.startMove(key, shownKeys)
                    },
                    onRemove = {
                        state.closeMenuToRemove(key, shownKeys)
                        onRemove(key)
                    },
                    onInfo = {
                        state.closeMenu(key)
                        onAppInfo(key)
                    },
                    onDismiss = { state.closeMenu(key) },
                    modifier = Modifier
                        .testTag(HomeTags.MENU)
                        .onFocusChanged { if (it.hasFocus) state.area = Area.MENU },
                )
            }
        }
    }
}
