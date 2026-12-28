package io.github.andrianleah.lanternfish.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.data.IconPack
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.core.ui.wrapVertically
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.AppTheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.color
import io.github.andrianleah.lanternfish.core.icons.IconSource
import io.github.andrianleah.lanternfish.designsystem.components.NavItem
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth
import java.time.Instant

/**
 * What the settings show: the settings, the installed icon packs, About, the Icons preview, where
 * the launcher's update stands, the version Lanternfish's own pack can update to, and when it last crashed.
 */
data class SettingsUiState(
    val settings: LauncherSettings,
    val iconPacks: List<IconPack>,
    val about: AboutInfo?,
    val iconPreview: List<IconSource>,
    val homeCount: Int,
    val update: UpdateState = UpdateState.NotChecked,
    val packUpdate: String? = null,
    val photos: BackgroundPhotos = BackgroundPhotos(),
    val usageAccess: Boolean = true,
    val lastCrash: Instant? = null,
)

/**
 * Where the rows begin, and what stays free above and under the focused one as a long section scrolls: above, as much as
 * the first row has at the top, with the section's name and description, so that the way back to it goes all the way.
 */
private val PanelTop = SettingsScreenTokens.Top

private class OpenedSheet(val origin: FocusRequester, val content: SheetContent)

private class SidebarEntry(val section: SettingsSection, @DrawableRes val icon: Int, @StringRes val label: Int, val tones: AppColorScheme)

private val SidebarSections = listOf(
    SidebarEntry(SettingsSection.HOME, DsR.drawable.ic_set_ui_home, R.string.settings_section_home, AppColorScheme.Own),
    SidebarEntry(SettingsSection.BACKGROUND, DsR.drawable.ic_set_ui_sparkle, R.string.settings_section_background, SettingsScreenTokens.Background),
    SidebarEntry(SettingsSection.ICONS, DsR.drawable.ic_set_ui_apps, R.string.settings_section_icons, SettingsScreenTokens.Icons),
    SidebarEntry(SettingsSection.SCREENSAVER, DsR.drawable.ic_set_ui_image, R.string.settings_section_screensaver, SettingsScreenTokens.Screensaver),
    SidebarEntry(SettingsSection.ABOUT, DsR.drawable.ic_set_ui_info, R.string.settings_section_about, AppColorScheme.About),
)

internal val SettingsSection.tones: AppColorScheme get() = SidebarSections.first { it.section == this }.tones

/**
 * Where focus is: in the panel (for Back), and on which section's sidebar item (so that a section
 * set from outside moves focus there). Plain fields, as nothing draws from them.
 */
private class FocusArea {
    var inPanel = false
    var sidebarSection: SettingsSection? = null

    /** The report was just left: focus goes back to its row. */
    var toReport = false

    /** Focus is on its way from the panel to the sidebar because the user went there. */
    var leavingPanel = false

    /** The panel's focused row went away, as when its icon pack is uninstalled: focus belongs in the panel still. */
    var lostRow = false
}

/**
 * The launcher's settings: the sections on the left, the open one's rows on the right, pickers in
 * sheets from the right. Settings open on [section]'s sidebar item, and moving focus there switches
 * the section; → enters the rows and ← comes back to the open section. Back from a row returns to
 * the sidebar, and from the sidebar calls [onBack]. ↑ and ↓ wrap around, in the sidebar and among the rows. A change
 * of [homeSignal] closes any sheet. A [section] set from
 * outside, as the system's screensaver settings do, closes any sheet and moves focus to its item.
 *
 * Background is there only with the home's blocks: the other styles fill the screen themselves.
 *
 * [onReportProblem] opens the report, and [onReport] is the way back from it: About opens on that row.
 *
 * [screensaver] draws the Screensaver panel.
 */
@Composable
fun SettingsScreen(
    section: SettingsSection,
    state: SettingsUiState,
    homeSignal: Int,
    onSection: (SettingsSection) -> Unit,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onDeviceSettings: () -> Unit,
    onOpenPack: () -> Unit,
    updateActions: UpdateActions,
    onBack: () -> Unit,
    photoActions: BackgroundPhotoActions = BackgroundPhotoActions(),
    onAllowUsage: () -> Unit = {},
    onReport: Boolean = false,
    onReportProblem: () -> Unit = {},
    screensaver: @Composable SectionScope.() -> Unit,
) {
    val entries = SidebarSections.filter { it.section != SettingsSection.BACKGROUND || state.settings.homeStyle == HomeStyle.BLOCKS }
    if (entries.none { it.section == section }) {
        LaunchedEffect(Unit) { onSection(SettingsSection.HOME) }
        return
    }
    val sidebar = remember { SettingsSection.entries.associateWith { FocusRequester() } }
    val deviceSettings = remember { FocusRequester() }
    val firstRow = remember { FocusRequester() }
    val lastRow = remember { FocusRequester() }
    val reportRow = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val area = remember { FocusArea().apply { toReport = onReport } }
    // Keyed by the section: a section set from outside drops the sheet in the same frame as the rows
    // it came from, so closing it never sends focus to a row that has left.
    var sheet by remember(section) { mutableStateOf<OpenedSheet?>(null) }
    var handledSignal by remember { mutableIntStateOf(homeSignal) }

    fun closeSheet() {
        val open = sheet ?: return
        sheet = null
        open.origin.requestFocus()
    }

    val openSheet: OpenSheet = { origin, content -> sheet = OpenedSheet(origin, content) }

    // On opening, and when the section comes from outside; moving focus in the sidebar is already there.
    LaunchedEffect(section) {
        // The old section's rows left with it: that is no lost row.
        area.lostRow = false
        if (area.toReport) reportRow.requestFocus()
        else if (area.sidebarSection != section) sidebar.getValue(section).requestFocus()
        area.toReport = false
    }

    // A row that went away with the focus: the section's first row takes it, once the system is done moving it.
    var rowsLost by remember { mutableIntStateOf(0) }
    LaunchedEffect(rowsLost) { if (area.lostRow) firstRow.requestFocus() }

    LaunchedEffect(homeSignal) {
        if (homeSignal == handledSignal) return@LaunchedEffect
        handledSignal = homeSignal
        closeSheet()
    }

    /**
     * A focus group of the screen: D-pad focus comes in through [enter] and leaves only towards
     * [exitsTo]. While a sheet is open it never comes in, so it cannot slip under the sheet.
     */
    fun Modifier.screenGroup(
        enter: () -> Unit,
        exitsTo: FocusDirection,
        wrap: (FocusDirection) -> Unit,
        leaving: () -> Unit = {},
        onFocus: (Boolean) -> Unit = {},
    ) = this
        .wrapVertically(focusManager, wrap)
        .onFocusChanged { onFocus(it.hasFocus) }
        .focusProperties {
            onEnter = {
                when {
                    requestedFocusDirection !in DpadDirections -> Unit
                    sheet != null -> cancelFocusChange()
                    else -> enter()
                }
            }
            onExit = {
                val direction = requestedFocusDirection
                if (direction in DpadDirections && direction != exitsTo) cancelFocusChange() else leaving()
            }
        }
        .focusGroup()

    // An open sheet handles Back itself, as its own handler registered after this one.
    BackHandler(enabled = sheet == null) {
        if (area.inPanel) sidebar.getValue(section).requestFocus() else onBack()
    }

    AppTheme(section.tones) {
    Box(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.settings_title),
            style = MaterialTheme.typography.displayMediumEmphasized,
            color = LauncherTheme.neutral.onSurface,
            modifier = Modifier.padding(start = LayoutTokens.MarginHorizontal, top = PanelTop),
        )

        Column(
            Modifier
                .padding(start = LayoutTokens.MarginHorizontal, top = SettingsScreenTokens.SidebarTop)
                .width(SettingsScreenTokens.SidebarWidth)
                .screenGroup(
                    enter = { sidebar.getValue(section).requestFocus() },
                    exitsTo = FocusDirection.Right,
                    wrap = {
                        if (it == FocusDirection.Up) deviceSettings.requestFocus()
                        else sidebar.getValue(entries.first().section).requestFocus()
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(SettingsScreenTokens.SidebarGap),
        ) {
            entries.forEach { entry ->
                NavItem(
                    icon = ImageVector.vectorResource(entry.icon),
                    label = stringResource(entry.label),
                    scheme = entry.tones,
                    selected = entry.section == section,
                    dot = entry.section == SettingsSection.ABOUT && state.update.release != null,
                    onClick = { firstRow.requestFocus() },
                    modifier = Modifier
                        .focusRequester(sidebar.getValue(entry.section))
                        .onFocusChanged {
                            if (it.isFocused && area.lostRow) {
                                // The system put it here, not the user: the section stays, and takes it back.
                            } else if (it.isFocused) {
                                area.sidebarSection = entry.section
                                if (entry.section != section) onSection(entry.section)
                            } else if (area.sidebarSection == entry.section) {
                                area.sidebarSection = null
                            }
                        }
                        .testTag(SettingsTags.section(entry.section)),
                )
            }
            SidebarDivider()
            NavItem(
                icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_settings),
                label = stringResource(R.string.settings_device_settings),
                scheme = AppColorScheme.Grey,
                onClick = onDeviceSettings,
                modifier = Modifier.focusRequester(deviceSettings).testTag(SettingsTags.DEVICE_SETTINGS),
            )
        }

        val scroll = remember(section) { ScrollState(0) }
        val density = LocalDensity.current
        val room = remember(density) { with(density) { Room(SettingsScreenTokens.RoomAbove.toPx(), SettingsScreenTokens.RoomUnder.toPx()) } }
        CompositionLocalProvider(LocalBringIntoViewSpec provides room) {
        Box(
            Modifier
                .padding(start = SettingsScreenTokens.PanelStart)
                .width(SettingRowWidth)
                .fillMaxHeight()
                .screenGroup(
                    enter = { firstRow.requestFocus() },
                    exitsTo = FocusDirection.Left,
                    wrap = {
                        // With Black there are no rows under the backgrounds: there is no other end.
                        val oneRow = section == SettingsSection.BACKGROUND && state.settings.background == Background.BLACK
                        if (!oneRow) (if (it == FocusDirection.Up) lastRow else firstRow).requestFocus()
                    },
                    // ←, Back and a sheet leave by asking; a row that goes away asks nothing.
                    leaving = { area.leavingPanel = true },
                    onFocus = {
                        area.lostRow = area.inPanel && !it && !area.leavingPanel
                        if (area.lostRow) rowsLost++
                        area.leavingPanel = false
                        area.inPanel = it
                    },
                )
                .verticalScroll(scroll)
                .padding(top = PanelTop, bottom = SettingsScreenTokens.PanelBottom),
        ) {
            val scope = remember(state.settings, onUpdate, openSheet) {
                SectionScope(state.settings, onUpdate, firstRow, lastRow, openSheet)
            }
            with(scope) {
                when (section) {
                    SettingsSection.HOME -> SectionHome(state.homeCount, state.usageAccess, onAllowUsage)
                    SettingsSection.BACKGROUND -> SectionBackground(state.photos, photoActions)
                    SettingsSection.ICONS -> SectionIcons(state.iconPacks, state.iconPreview, state.packUpdate, onOpenPack)
                    SettingsSection.SCREENSAVER -> screensaver()
                    SettingsSection.ABOUT -> SectionAbout(state.about, state.update, updateActions, state.lastCrash, reportRow, onReportProblem)
                }
            }
        }
        }

        sheet?.let { open -> key(open) { open.content(::closeSheet) } }
    }
    }
}

/** Scrolls by the least that leaves the focused row this much room [above] and [under] it. */
private class Room(private val above: Float, private val under: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
        offset < above -> offset - above
        offset + size > containerSize - under -> offset + size - (containerSize - under)
        else -> 0f
    }
}

/** The line between the sections and Device settings. */
@Composable
private fun SidebarDivider() {
    Box(Modifier.width(SettingsScreenTokens.SidebarWidth).height(SettingsScreenTokens.DividerHeight), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .padding(horizontal = SettingsScreenTokens.DividerInset)
                .fillMaxWidth()
                .height(SettingsScreenTokens.DividerThickness)
                .background(LauncherTheme.neutral.surfaceContainerHigh),
        )
    }
}
