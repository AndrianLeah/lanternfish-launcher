package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.icons.IconSource
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme
import io.github.andrianleah.lanternfish.designsystem.R

/** The fill of a focused row, and what is written on it. */
internal val focusFill: Color @Composable get() = LocalAppColorScheme.current?.colors?.primary ?: LauncherTheme.neutral.inverseSurface
internal val focusInk: Color @Composable get() = LocalAppColorScheme.current?.colors?.onPrimary ?: LauncherTheme.neutral.inverseOnSurface

enum class RowKind { VALUE, SWITCH, INFO }

/** Where a row is in its group: the rows of a group are joined, and only its outer corners are round. */
enum class RowPlace(internal val top: Boolean, internal val bottom: Boolean) {
    ONLY(true, true),
    FIRST(true, false),
    MIDDLE(false, false),
    LAST(false, true),
}

private val LocalRowPlace = staticCompositionLocalOf { RowPlace.ONLY }

val SettingRowWidth = SettingRowTokens.Width

/** Rows that belong together, joined. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, rows: RowGroupScope.() -> Unit) {
    val all = RowGroupScope().apply(rows).rows
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SettingRowTokens.GroupGap)) {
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
private fun rowShape(focused: Boolean, focusCorner: Dp = SettingRowTokens.FocusCorner): Shape {
    val place = LocalRowPlace.current
    @Composable
    fun corner(outer: Boolean): Dp {
        val target = if (focused) focusCorner else if (outer) SettingRowTokens.OuterCorner else SettingRowTokens.InnerCorner
        return animateDpAsState(target, LauncherMotion.settle(), label = "corner").value
    }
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
            modifier.width(SettingRowWidth).height(SettingRowTokens.Height)
                .background(LauncherTheme.neutral.surfaceContainer, rowShape(false)).padding(RowPadding),
            horizontalArrangement = Arrangement.spacedBy(SettingRowTokens.Gap),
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
                tint = if (focused) focusInk else ComponentColors.TileIcon,
                modifier = Modifier.size(SettingRowTokens.ChevronSize),
            )
            RowKind.SWITCH -> LauncherSwitch(checked, focused)
            RowKind.INFO -> Unit
        }
    }
}

private val RowPadding = PaddingValues(start = SettingRowTokens.PaddingStart, end = SettingRowTokens.PaddingEnd)

@Composable
private fun FocusRow(
    onClick: () -> Unit,
    modifier: Modifier,
    size: DpSize = DpSize(SettingRowWidth, SettingRowTokens.Height),
    padding: PaddingValues = RowPadding,
    content: @Composable RowScope.(focused: Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val neutral = LauncherTheme.neutral
    FlatSurface(
        onClick = onClick,
        shape = rowShape(focused, focusCorner = size.height / 2),
        container = if (focused) focusFill else neutral.surfaceContainer,
        content = if (focused) focusInk else neutral.onSurface,
        interactionSource = interaction,
        modifier = modifier.size(size),
    ) {
        Row(
            Modifier.fillMaxSize().padding(padding),
            horizontalArrangement = Arrangement.spacedBy(SettingRowTokens.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content(focused)
        }
    }
}

/** A choice on a page that has nothing else: its [icon] on a shape, what it is, and [about], what it does. */
@Composable
fun WayOutRow(label: String, about: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FocusRow(onClick, modifier, WayOutRowTokens.Size, PaddingValues(horizontal = WayOutRowTokens.PaddingHorizontal)) { focused ->
        ShapeBadge(icon, label, Modifier.size(SettingRowTokens.BadgeSize))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(WayOutRowTokens.TextGap)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (focused) focusInk else LauncherTheme.neutral.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                about,
                style = MaterialTheme.typography.bodySmall,
                color = if (focused) focusInk else ComponentColors.ToolbarIcon,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The label takes the free width; the value sits right after it, and leaves it room. */
@Composable
private fun RowScope.RowTexts(label: String, value: String?, icon: ImageVector, focused: Boolean) {
    ShapeBadge(icon, label, Modifier.size(SettingRowTokens.BadgeSize))
    Text(
        label,
        style = MaterialTheme.typography.bodyLarge,
        color = if (focused) focusInk else LauncherTheme.neutral.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
    if (value != null) {
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (focused) focusInk else ComponentColors.ToolbarIcon,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.widthIn(max = SettingRowTokens.ValueMaxWidth),
        )
    }
}

/** An [icon] on a shape, which [key] picks, in dark tones of the section's colour. */
@Composable
fun ShapeBadge(icon: ImageVector, key: String, modifier: Modifier = Modifier, scheme: AppColorScheme = LocalAppColorScheme.current ?: AppColorScheme.Own) {
    val art = rememberIconArt(remember(icon) { IconSource.Glyph(icon) })
    val shape = rememberAppShape(key)
    val back = scheme.colors.secondaryContainer
    val ink = scheme.colors.primaryFixed
    Spacer(
        modifier.drawBehind {
            with(shape) { drawShape(center, size.minDimension / 2, 0f, back) }
            with(art) { drawIcon(center, size.minDimension * 0.5f, ink, back) }
        },
    )
}

/**
 * A row whose few [options] are all there to see, each with its [text], joined in one bar. ← and → go to the one before and after it at once,
 * and OK to the next, around the end; ← on the first leaves the row, as on any other.
 */
@Composable
fun <T> SegmentRow(
    label: String,
    icon: ImageVector,
    options: List<T>,
    text: @Composable (T) -> String,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val at = options.indexOf(selected)
    FocusRow(
        onClick = { onSelect(options[(at + 1) % options.size]) },
        modifier = modifier.onPreviewKeyEvent { event ->
            val step = when (event.key) {
                Key.DirectionLeft -> -1
                Key.DirectionRight -> 1
                else -> return@onPreviewKeyEvent false
            }
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val next = at + step
            when {
                next in options.indices -> onSelect(options[next])
                // A key held down stops at the end: only a new press leaves.
                step < 0 && event.nativeKeyEvent.repeatCount == 0 -> return@onPreviewKeyEvent false
            }
            true
        },
    ) { focused ->
        RowTexts(label, null, icon, focused)
        Row(horizontalArrangement = Arrangement.spacedBy(SegmentTokens.Gap)) {
            options.forEachIndexed { i, option -> Segment(text(option), i == at, i == 0, i == options.lastIndex, focused) }
        }
    }
}

@Composable
private fun Segment(text: String, on: Boolean, first: Boolean, last: Boolean, focused: Boolean) {
    val scheme = LocalAppColorScheme.current ?: AppColorScheme.Own
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val fill by animateColorAsState(
        when {
            on -> if (focused) scheme.colors.onPrimary else scheme.colors.primary
            focused -> scheme.shapeInFocus
            else -> LauncherTheme.neutral.surfaceContainerHighest
        },
        fade,
        label = "fill",
    )
    val ink by animateColorAsState(
        when {
            on -> if (focused) scheme.colors.onSecondaryContainer else scheme.colors.onPrimary
            focused -> scheme.colors.onPrimary
            else -> ComponentColors.TileIcon
        },
        fade,
        label = "ink",
    )
    @Composable
    fun to(value: Dp) = animateDpAsState(value, LauncherMotion.swell(), label = "segment").value.coerceAtLeast(0.dp)
    val start = to(if (on || first) SegmentTokens.RoundCorner else SegmentTokens.InnerCorner)
    val end = to(if (on || last) SegmentTokens.RoundCorner else SegmentTokens.InnerCorner)
    Box(
        Modifier
            .semantics { selected = on }
            .height(SegmentTokens.Height)
            .background(fill, RoundedCornerShape(start, end, end, start))
            .defaultMinSize(minWidth = SegmentTokens.MinWidth)
            .padding(horizontal = to(if (on) SegmentTokens.SelectedPadding else SegmentTokens.Padding)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLargeEmphasized, color = ink, maxLines = 1)
    }
}
