package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** The settings: the title and the sidebar on the left, the section's panel of rows on the right. */
internal object SettingsScreenTokens {
    /** The colours of the sections, each drawn as an app's; Home takes the launcher's own. */
    val Background = AppColorScheme(Hue(-0.1126f, 0.065f))
    val Icons = AppColorScheme(Hue(0.0181f, 0.1287f))
    val Screensaver = AppColorScheme(Hue(-0.0727f, -0.1078f))
    val About = AppColorScheme(Hue(0.1158f, 0.059f))

    /** Where the title and the panel begin, and where the panel's last row ends. */
    val Top = 84.dp
    val PanelBottom = 84.dp

    /** What stays free above and under the focused row as a long section scrolls. */
    val RoomAbove = 340.dp
    val RoomUnder = 110.dp

    val SidebarTop = 214.dp
    val SidebarWidth = 430.dp
    val SidebarGap = 4.dp

    /** The left edge of every row. */
    val PanelStart = 610.dp
    val PanelGap = 16.dp
    val DescriptionGap = 2.dp

    /** The line between the sections and Device settings. */
    val DividerHeight = 21.dp
    val DividerInset = 24.dp
    val DividerThickness = 1.5.dp
}

/** The icon section's strip of sample icons. */
internal object IconStripTokens {
    val Height = 132.dp
    val Corner = CornerTokens.LargeIncreased
    val Padding = 24.dp
    val Gap = 32.dp
}

/** The sheets of the settings: their rows, the photos to choose from, and an update's notes. */
internal object SheetContentTokens {
    val RowGap = 4.dp
    val PhotoGap = 4.dp
    val NotesGap = 8.dp
    val NotesBottom = 16.dp
    val BulletGap = 16.dp
}

