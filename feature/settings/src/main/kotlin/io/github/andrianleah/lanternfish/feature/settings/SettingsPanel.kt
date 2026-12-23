package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme
import io.github.andrianleah.lanternfish.designsystem.color
import io.github.andrianleah.lanternfish.designsystem.components.PreviewOption
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth

/** A sheet over the whole screen; it calls `close` when it is done. */
internal typealias SheetContent = @Composable (close: () -> Unit) -> Unit

/** Opens a sheet over the whole screen; focus returns to `origin` when it closes. */
internal typealias OpenSheet = (origin: FocusRequester, content: SheetContent) -> Unit

/** The space between a panel's groups of rows. */
internal val PanelGap = SettingsScreenTokens.PanelGap

/**
 * What every section works with: the stored [settings] and how to change them, [firstRow], the target of → from the
 * sidebar, [lastRow], for ↑ from the first, and the sheet opener. A section's first focusable row takes the one, and its
 * last the other.
 */
class SectionScope internal constructor(
    val settings: LauncherSettings,
    val onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    val firstRow: FocusRequester,
    val lastRow: FocusRequester,
    internal val openSheet: OpenSheet,
)

/** A row of previews: ↑ and ↓ come in on the [selected] one, not on the nearest. */
@Composable
private fun PreviewRow(selected: FocusRequester, content: @Composable RowScope.() -> Unit) = Row(
    Modifier
        .focusProperties {
            onEnter = { if (requestedFocusDirection == FocusDirection.Up || requestedFocusDirection == FocusDirection.Down) selected.requestFocus() }
        }
        .focusGroup(),
    content = content,
)

/** A choice shown by its looks. → from the sidebar lands on the [selected] one, and OK on it changes nothing. */
@Composable
internal fun SectionScope.PreviewChoice(
    label: String,
    selected: Boolean,
    width: Dp,
    onClick: () -> Unit,
    tag: String,
    preview: @Composable (Modifier) -> Unit,
) = PreviewOption(
    label = label,
    selected = selected,
    width = width,
    onClick = onClick,
    modifier = Modifier.then(if (selected) Modifier.focusRequester(firstRow) else Modifier).testTag(tag),
    preview = preview,
)

/** A section's [styles] side by side, each with its [text] and [preview], in the section's first row. */
@Composable
internal fun <T> SectionScope.StyleRow(
    styles: List<T>,
    text: @Composable (T) -> String,
    selected: T,
    onSelect: (T) -> Unit,
    tag: (T) -> String,
    preview: @Composable (T, Modifier) -> Unit,
) = PreviewRow(selected = firstRow) {
    styles.forEach { style ->
        PreviewChoice(
            label = text(style),
            selected = style == selected,
            width = SettingRowWidth / styles.size,
            onClick = { if (style != selected) onSelect(style) },
            tag = tag(style),
        ) { preview(style, it) }
    }
}

/** A section's panel: its title and description, then its rows. */
@Composable
internal fun SettingsPanel(title: String, description: String, rows: @Composable ColumnScope.() -> Unit) =
    SettingsPanel(
        title = title,
        description = { PanelDescription(description) },
        rows = rows,
    )

/** A section's panel whose description is drawn by the section, such as a notice in its place. */
@Composable
internal fun SettingsPanel(
    title: String,
    description: @Composable () -> Unit,
    rows: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PanelGap)) {
        Text(
            title,
            style = MaterialTheme.typography.displayMediumEmphasized,
            color = (LocalAppColorScheme.current ?: AppColorScheme.Own).heading,
            modifier = Modifier.testTag(SettingsTags.TITLE),
        )
        description()
        Spacer(Modifier.height(SettingsScreenTokens.DescriptionGap))
        rows()
    }
}

/** A panel's description line, under its title. */
@Composable
internal fun PanelDescription(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = LauncherTheme.neutral.onSurfaceVariant)
}
