package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppTones
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R

/** The colour of what is shown: a section of the settings, or the app whose menu is open; null for the launcher's white. */
val LocalTones = compositionLocalOf<AppTones?> { null }

/** The fill of a focused row, and what is written on it. */
internal val focusFill: Color @Composable get() = LocalTones.current?.solid ?: LauncherColors.FocusSurface
internal val focusInk: Color @Composable get() = LocalTones.current?.ink ?: LauncherColors.FocusOnSurface

enum class RowKind { VALUE, SWITCH, INFO }

/** Where a row is in its group: the rows of a group are joined, and only its outer corners are round. */
enum class RowPlace(internal val top: Boolean, internal val bottom: Boolean) {
    ONLY(true, true),
    FIRST(true, false),
    MIDDLE(false, false),
    LAST(false, true),
}

private val LocalRowPlace = staticCompositionLocalOf { RowPlace.ONLY }

val SettingRowWidth = 1214.dp
private val RowHeight = 104.dp

/** Rows that belong together, joined. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, rows: RowGroupScope.() -> Unit) {
    val all = RowGroupScope().apply(rows).rows
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        all.forEachIndexed { i, row ->
            val place = when {
                all.size == 1 -> RowPlace.ONLY
                i == 0 -> RowPlace.FIRST
                i == all.lastIndex -> RowPlace.LAST
                else -> RowPlace.MIDDLE
            }
            CompositionLocalProvider(LocalRowPlace provides place) { row() }
        }
    }
}

class RowGroupScope internal constructor() {
    internal val rows = ArrayList<@Composable () -> Unit>()

    fun row(content: @Composable () -> Unit) {
        rows += content
    }
}

@Composable
private fun rowShape(focused: Boolean): Shape {
    val place = LocalRowPlace.current
    @Composable
    fun corner(outer: Boolean) = animateDpAsState(if (focused) 52.dp else if (outer) 44.dp else 14.dp, LauncherMotion.settle(), label = "corner").value
    val top = corner(place.top)
    val bottom = corner(place.bottom)
    return RoundedCornerShape(top, top, bottom, bottom)
}

/** A row of the settings: its [icon] on a shape, what it is, and its value or its switch. An INFO row takes no focus. */
@Composable
fun SettingRow(
    label: String,
    value: String?,
    kind: RowKind,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    checked: Boolean = false,
    onClick: () -> Unit = {},
) {
    if (kind == RowKind.INFO) {
        Row(
            modifier.width(SettingRowWidth).height(RowHeight).background(LauncherColors.Tile, rowShape(false)).padding(RowPadding),
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowTexts(label, value, icon, focused = false)
        }
        return
    }
    FocusRow(onClick, modifier) { focused ->
        RowTexts(label, value, icon, focused)
        when (kind) {
            RowKind.VALUE -> Icon(
                ImageVector.vectorResource(R.drawable.ic_set_ui_chevron),
                contentDescription = null,
                tint = if (focused) focusInk else LauncherColors.ContentIcon,
                modifier = Modifier.size(32.dp),
            )
            RowKind.SWITCH -> LauncherSwitch(checked, focused)
            RowKind.INFO -> Unit
        }
    }
}

private val RowPadding = PaddingValues(start = 24.dp, end = 30.dp)

@Composable
private fun FocusRow(onClick: () -> Unit, modifier: Modifier, content: @Composable RowScope.(focused: Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        shape = rowShape(focused),
        container = if (focused) focusFill else LauncherColors.Tile,
        content = if (focused) focusInk else LauncherColors.ContentPrimary,
        interactionSource = interaction,
        modifier = modifier.width(SettingRowWidth).height(RowHeight),
    ) {
        Row(
            Modifier.fillMaxSize().padding(RowPadding),
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content(focused)
        }
    }
}

/** The label takes the free width; the value sits right after it, and leaves it room. */
@Composable
private fun RowScope.RowTexts(label: String, value: String?, icon: ImageVector, focused: Boolean) {
    ShapeBadge(icon, label, Modifier.size(64.dp))
    Text(
        label,
        style = LauncherType.Row,
        color = if (focused) focusInk else LauncherColors.ContentPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
    if (value != null) {
        Text(
            value,
            style = LauncherType.Date,
            color = if (focused) focusInk else LauncherColors.ContentToolbar,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.widthIn(max = 640.dp),
        )
    }
}

/** An [icon] on a shape, which [key] picks, in dark tones of the section's colour. */
@Composable
fun ShapeBadge(icon: ImageVector, key: String, modifier: Modifier = Modifier, tones: AppTones = LocalTones.current ?: AppTones.Own) {
    val art = rememberIconArt(remember(icon) { IconSource.Glyph(icon) })
    val shape = rememberAppShape(key)
    Spacer(
        modifier.drawBehind {
            with(shape) { drawShape(center, size.minDimension / 2, 0f, tones.label) }
            with(art) { drawIcon(center, size.minDimension * 0.5f, tones.dimIcon, tones.label) }
        },
    )
}

/**
 * A row whose few [options] are all there to see, joined in one bar. ← and → go to the one before and after it at once,
 * and OK to the next, around the end; ← on the first leaves the row, as on any other.
 */
@Composable
fun <T> SegmentRow(
    label: String,
    icon: ImageVector,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val at = options.indexOfFirst { it.first == selected }
    FocusRow(
        onClick = { onSelect(options[(at + 1) % options.size].first) },
        modifier = modifier.onPreviewKeyEvent { event ->
            val step = when (event.key) {
                Key.DirectionLeft -> -1
                Key.DirectionRight -> 1
                else -> return@onPreviewKeyEvent false
            }
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val next = at + step
            when {
                next in options.indices -> onSelect(options[next].first)
                // A key held down stops at the end: only a new press leaves.
                step < 0 && event.nativeKeyEvent.repeatCount == 0 -> return@onPreviewKeyEvent false
            }
            true
        },
    ) { focused ->
        RowTexts(label, null, icon, focused)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            options.forEachIndexed { i, (_, text) -> Segment(text, i == at, i == 0, i == options.lastIndex, focused) }
        }
    }
}

@Composable
private fun Segment(text: String, on: Boolean, first: Boolean, last: Boolean, focused: Boolean) {
    val tones = LocalTones.current ?: AppTones.Own
    val fade = tween<Color>(LauncherMotion.COLOR_FADE_MS)
    val fill by animateColorAsState(
        when {
            on -> if (focused) tones.ink else tones.solid
            focused -> tones.solidShape
            else -> LauncherColors.TileShape
        },
        fade,
        label = "fill",
    )
    val ink by animateColorAsState(
        when {
            on -> if (focused) tones.onLabel else tones.ink
            focused -> tones.ink
            else -> LauncherColors.ContentIcon
        },
        fade,
        label = "ink",
    )
    @Composable
    fun to(value: Dp) = animateDpAsState(value, LauncherMotion.swell(), label = "segment").value.coerceAtLeast(0.dp)
    val start = to(if (on || first) 34.dp else 14.dp)
    val end = to(if (on || last) 34.dp else 14.dp)
    Box(
        Modifier
            .semantics { selected = on }
            .height(68.dp)
            .background(fill, RoundedCornerShape(start, end, end, start))
            .defaultMinSize(minWidth = 80.dp)
            .padding(horizontal = to(if (on) 34.dp else 22.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = LauncherType.Chip, color = ink, maxLines = 1)
    }
}
