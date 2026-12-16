package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.material3.MaterialTheme
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.byDigits
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.BasicText
import io.github.andrianleah.lanternfish.core.apps.BoardPlan
import io.github.andrianleah.lanternfish.core.apps.Cell
import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.components.BoardAdd
import io.github.andrianleah.lanternfish.designsystem.components.BoardButton
import io.github.andrianleah.lanternfish.designsystem.components.BoardTile
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import kotlin.math.roundToInt

/** The board of the apps [keys], in this order, with the sizes the user gave to some. */
internal fun HomeLook.plan(keys: List<String>): BoardPlan = BoardPlan.of(keys.map(sizes::get))

private val BoardTop = BoardHomeTokens.Top
private val BoardHeight = BoardHomeTokens.Height
private val BoardGap = BoardHomeTokens.Gap

/** The board is drawn for a screen 1920 wide, as everything is; a cell's share of it, with the gaps taken out. */
private val BoardWidth = BoardHomeTokens.ScreenWidth - HomeMargin * 2
private val CellWidth = (BoardWidth - BoardGap * (BoardPlan.COLUMNS - 1)) / BoardPlan.COLUMNS

/** How much larger than the others the focused tile's columns and rows are: more when it has only one. */
private const val ONE_COLUMN = 1.42f
private const val TWO_COLUMNS = 1.2f
private const val ONE_ROW = 1.3f
private const val TWO_ROWS = 1.06f

private fun <T> boardSpring() = BoardHomeTokens.tileSpring<T>()

/**
 * The board: the clock, the launcher's buttons and the apps as tiles of different sizes, three rows tall. The focused
 * tile grows and the others make room. A board wider than the screen moves on a block of apps at a time.
 */
@Composable
internal fun BoardHome(
    state: HomeState,
    shown: List<HomeCard>,
    sizes: Map<String, TileSize>,
    time: String,
    date: String,
    actions: HomeActions,
    updateAvailable: Boolean,
    entrance: Entrance?,
) {
    val keys = shown.map { it.packageName }
    val plan = remember(keys, sizes) { HomeLook(sizes = sizes).plan(keys) }
    // In this order everywhere below: the apps, the Add tile, All apps, Settings.
    val cells = plan.tiles + plan.add + BoardPlan.ALL_APPS + BoardPlan.SETTINGS
    val addAt = shown.size
    val focused = when {
        state.area == Area.TOOLBAR && state.open == null -> if (state.lastToolbar == state.settings) addAt + 2 else addAt + 1
        state.current == ADD_KEY -> addAt
        else -> shown.indexOfFirst { it.packageName == state.current }
    }
    val grown = cells.getOrNull(focused)
    // A block at a time, whole inside the margins at the end of the screen: the clock is there with the first one.
    val blockEnd = (BoardPlan.HEAD + (BoardPlan.blockOf(grown?.column ?: 0) + 1) * BoardPlan.BLOCK).coerceAtMost(plan.columns)
    val before = (blockEnd - BoardPlan.COLUMNS).coerceAtLeast(0)
    // The focused tile takes its room from the columns on the screen: those beyond it keep their place.
    val widths = List(plan.columns) { share(grown?.columns, it, before until before + BoardPlan.COLUMNS, ONE_COLUMN, TWO_COLUMNS) }
    val columns = widths.mapIndexed { i, width -> track(i, width) }
    val rows = List(BoardPlan.ROWS) { track(it, share(grown?.rows, it, 0 until BoardPlan.ROWS, ONE_ROW, TWO_ROWS)) }

    val scroll = animateDpAsState((CellWidth + BoardGap) * before, boardSpring(), label = "scroll")

    val requesters = shown.map { state.requester(it.packageName) } + state.requester(ADD_KEY) + state.allApps + state.settings
    fun Modifier.tile(index: Int, tag: String) = this
        .focusProperties {
            fun to(dx: Int, dy: Int) = BoardPlan.neighbour(cells, index, dx, dy)?.let(requesters::get) ?: FocusRequester.Cancel
            left = to(-1, 0)
            right = to(1, 0)
            up = to(0, -1)
            down = to(0, 1)
        }
        .focusRequester(requesters[index])
        .testTag(tag)
        .entering(entrance, index)

    Box(Modifier.fillMaxSize()) {
        val places = cells.mapIndexed { i, cell -> key(shown.getOrNull(i)?.packageName ?: "own ${i - addAt}") { place(cell) } }
        Layout(
            modifier = Modifier.fillMaxSize().focusGroup(),
            content = {
                val tones = shown.firstOrNull { it.packageName == state.current }?.tones ?: shown.firstOrNull()?.tones ?: AppColorScheme.Grey
                BoardClock(time, date, tones, (entrance?.frame() ?: Modifier))
                shown.forEachIndexed { i, card ->
                    val key = card.packageName
                    key(key) {
                        BoardTile(
                            name = card.label,
                            icon = card.icon,
                            scheme = card.tones,
                            size = plan.sizes[i],
                            open = state.open == key,
                            moving = state.move?.packageName == key,
                            onClick = { actions.launch(key) },
                            onLongClick = { state.openMenu(key) },
                            shapeKey = key,
                            modifier = Modifier.onFocusChanged { state.onRowFocus(key, it.isFocused) }.reportBounds(state, key).tile(i, HomeTags.card(key)),
                        )
                    }
                }
                key(ADD_KEY) {
                    BoardAdd(
                        stringResource(R.string.home_add_card),
                        focused = state.open == ADD_KEY,
                        onClick = actions.add,
                        tall = plan.add.height > 1,
                        modifier = Modifier.onFocusChanged { state.onRowFocus(ADD_KEY, it.isFocused) }.reportBounds(state, ADD_KEY).tile(addAt, HomeTags.ADD),
                    )
                }
                fun own(requester: FocusRequester) = Modifier.onFocusChanged {
                    if (it.isFocused) {
                        state.area = Area.TOOLBAR
                        state.lastToolbar = requester
                    }
                }
                BoardButton(
                    ImageVector.vectorResource(DsR.drawable.ic_set_ui_apps),
                    stringResource(R.string.home_all_apps),
                    focused = focused == addAt + 1,
                    onClick = actions.allApps,
                    modifier = own(state.allApps).tile(addAt + 1, HomeTags.ALL_APPS),
                )
                BoardButton(
                    ImageVector.vectorResource(DsR.drawable.ic_set_ui_settings),
                    stringResource(R.string.home_settings),
                    focused = focused == addAt + 2,
                    onClick = actions.settings,
                    modifier = own(state.settings).tile(addAt + 2, HomeTags.SETTINGS),
                    dot = updateAvailable,
                )
            },
        ) { measurables, constraints ->
            val gap = BoardGap.toPx()
            val margin = HomeMargin.toPx()
            val cellHeight = (BoardHeight.toPx() - gap * (BoardPlan.ROWS - 1)) / BoardPlan.ROWS
            val xs = edges(columns.map { it.value }, CellWidth.toPx(), gap)
            val ys = edges(rows.map { it.value }, cellHeight, gap)
            val left = margin - scroll.value.toPx()
            fun rect(x: Float, y: Float, w: Float, h: Float) =
                Rect(left + at(xs, x), BoardTop.toPx() + at(ys, y), left + at(xs, x + w) - gap, BoardTop.toPx() + at(ys, y + h) - gap)
            val clock = BoardPlan.CLOCK
            val rects = listOf(rect(clock.column.toFloat(), clock.row.toFloat(), clock.width.toFloat(), clock.height.toFloat())) +
                places.map { rect(it.x.value, it.y.value, it.w.value, it.h.value) }
            val placeables = measurables.mapIndexed { i, m ->
                m.measure(Constraints.fixed(rects[i].width.roundToInt().coerceAtLeast(1), rects[i].height.roundToInt().coerceAtLeast(1)))
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeables.forEachIndexed { i, p -> p.place(rects[i].left.roundToInt(), rects[i].top.roundToInt()) }
            }
        }
        if (state.move != null) HomeHint(R.string.home_move_hint, top = BoardHomeTokens.MoveHintTop)
    }
}

/** How wide column, or how tall row, [index] is, 1 being its share: [grown] ones more, and the others of [among] less. */
private fun share(grown: IntRange?, index: Int, among: IntRange, one: Float, two: Float): Float {
    val count = among.count()
    val many = grown?.count() ?: 0
    // One that is wide already, as the Add tile of a home with few apps, has no need to grow.
    val more = when (many) {
        1 -> one
        2 -> two
        else -> 1f
    }
    return when {
        grown == null || many >= count || index !in among -> 1f
        index in grown -> more
        else -> (count - many * more) / (count - many)
    }
}

@Composable
private fun track(index: Int, share: Float): State<Float> = key(index) { animateFloatAsState(share, boardSpring(), label = "track") }

private class Spot(val x: State<Float>, val y: State<Float>, val w: State<Float>, val h: State<Float>)

/** Where a tile is, in cells, on its way to [cell] when the board is arranged anew. */
@Composable
private fun place(cell: Cell): Spot {
    @Composable
    fun to(v: Int) = animateFloatAsState(v.toFloat(), boardSpring(), label = "place")
    return Spot(to(cell.column), to(cell.row), to(cell.width), to(cell.height))
}

/** Where each track begins, in pixels, and where one after the last would. */
private fun edges(tracks: List<Float>, cell: Float, gap: Float): FloatArray {
    val edges = FloatArray(tracks.size + 1)
    tracks.forEachIndexed { i, share -> edges[i + 1] = edges[i] + share * cell + gap }
    return edges
}

/** The place of [track] among [edges], which may be between two of them, or past the ends while a tile springs. */
private fun at(edges: FloatArray, track: Float): Float {
    val i = track.toInt().coerceIn(0, edges.size - 2)
    return edges[i] + (edges[i + 1] - edges[i]) * (track - i)
}

/** The clock's tile, in the current app's colour: the hour over the minutes, as large as the tile. */
@Composable
private fun BoardClock(time: String, date: String, tones: AppColorScheme, modifier: Modifier) {
    val fade = BoardHomeTokens.ClockFade
    val back = animateColorAsState(tones.colors.surface, fade, label = "back")
    val hour = animateColorAsState(tones.colors.onSurface, fade, label = "hour")
    val minute = animateColorAsState(tones.shapeInFocus, fade, label = "minute")
    Box(modifier.fillMaxSize().drawBehind { drawRoundRect(back.value, cornerRadius = CornerRadius(BoardHomeTokens.ClockCorner.toPx())) }) {
        val digits = HeroType.Digits.copy(fontSize = BoardHomeTokens.ClockDigits)
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                // Measured once at one size: the tile changes size with every move of the focus.
                val scale = minOf(size.height * BoardHomeTokens.CLOCK_HEIGHT_SHARE, size.width * BoardHomeTokens.CLOCK_WIDTH_SHARE) /
                    BoardHomeTokens.ClockDigits.toPx()
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            },
        ) {
            val start = BoardHomeTokens.ClockDigitsStart
            val top = BoardHomeTokens.ClockDigitsTop
            val size = BoardHomeTokens.ClockDigits.value
            BasicText(time.substringBefore(':'), Modifier.offset(start, top.dp).byDigits(size.dp), style = digits, maxLines = 1, softWrap = false, color = { hour.value })
            BasicText(
                time.substringAfter(':'),
                Modifier.offset(start, (top + size * BoardHomeTokens.MINUTE_DROP).dp).byDigits(size.dp),
                style = digits,
                maxLines = 1,
                softWrap = false,
                color = { minute.value },
            )
        }
        BasicText(
            date,
            Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(
                start = BoardHomeTokens.ClockDateStart,
                end = BoardHomeTokens.ClockDateEnd,
                bottom = BoardHomeTokens.ClockDateBottom,
            ),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            color = { hour.value },
        )
    }
}
