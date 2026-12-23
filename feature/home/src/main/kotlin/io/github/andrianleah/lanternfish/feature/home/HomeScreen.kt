package io.github.andrianleah.lanternfish.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.TileSize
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
    val state = rememberHomeState(initialFocus, homeSignal, keys, board = look.style == HomeStyle.BOARD)
    val byKey = cards.associateBy { it.packageName }
    val shown = state.order(keys).mapNotNull { byKey[it] }
    val order = shown.map { it.packageName }
    val shownKeys by rememberUpdatedState(order)
    // Only a board has a plan, for its tiles and for the sizes its menu offers.
    val plan = remember(order, look.sizes) { lazy(LazyThreadSafetyMode.NONE) { look.plan(order) } }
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
        val scene = HomeScene(state, shown, time, date, h24, actions, updateAvailable, entrance)
        when (look.style) {
            HomeStyle.BLOCKS -> scene.BlocksHome()
            HomeStyle.STAGE -> scene.StageHome()
            HomeStyle.BOARD -> scene.BoardHome(plan.value)
        }

        val menuCard = state.menuFor?.let { byKey[it] }
        val anchor = state.menuFor?.let { state.bounds[it] }
        if (menuCard != null && anchor != null) {
            val key = menuCard.packageName
            val size = if (look.style == HomeStyle.BOARD) plan.value.sizes.getOrNull(order.indexOf(key)) else null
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
