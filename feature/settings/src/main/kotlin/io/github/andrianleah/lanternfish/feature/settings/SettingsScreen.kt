package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import io.github.andrianleah.lanternfish.designsystem.AppTheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth
import io.github.andrianleah.lanternfish.designsystem.components.NavItem
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme
import io.github.andrianleah.lanternfish.designsystem.color
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.color.Hue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.core.ui.wrapVertically
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/**
 * What the settings show: the settings, the installed icon packs (package, label), About, the Icons preview, where
 * the launcher's update stands and the version Lanternfish's own pack can update to.
 */
data class SettingsUiState(
    val settings: LauncherSettings,
    val iconPacks: List<Pair<String, String>>,
    val about: AboutInfo?,
    val iconPreview: List<IconSource>,
    val homeCount: Int,
    val update: UpdateState = UpdateState.NotChecked,
    val packUpdate: String? = null,
    val photos: BackgroundPhotos = BackgroundPhotos(),
    val usageAccess: Boolean = true,
)

/** Test tags of the settings' parts. */
internal object SettingsTags {
    const val TITLE = "settings.title"
    const val DEVICE_SETTINGS = "settings.device_settings"
    const val LAST_USED = "settings.lastUsed"
    const val CLOCK = "settings.clock"
    const val ORDER = "settings.order"
    const val SYSTEM_APPS = "settings.systemApps"
    const val INTENSITY = "settings.intensity"
    const val TINT = "settings.tint"
    const val PHOTO_FOLDER = "settings.photoFolder"
    const val PHOTO_TIME = "settings.photoTime"
    const val OPEN_PACK = "settings.openPack"
    const val ICON_PACK = "settings.iconPack"
    const val MISSING_ICON = "settings.missingIcon"
    const val UPDATES = "settings.updates"
    const val UPDATES_AUTO = "settings.updatesAuto"
    const val UPDATE_STATUS = "settings.updateStatus"
    const val UPDATE_STEP = "settings.updateStep"
    const val LICENSES = "settings.licenses"
    const val FOLDER = "settings.folder"
    const val START_DELAY = "settings.startDelay"
    const val PHOTO_SECONDS = "settings.photoSeconds"
    const val PHOTO_ORDER = "settings.photoOrder"
    const val PORTRAITS = "settings.portraits"
    const val CAPTIONS = "settings.captions"
    const val NIGHT_CLOCK = "settings.nightClock"
    const val START_NOW = "settings.startNow"
    fun section(section: SettingsSection) = "settings.section.${section.name}"
    fun homeStyle(style: HomeStyle) = "settings.home.${style.name}"
    fun saverStyle(style: ScreensaverStyle) = "settings.screensaver.${style.name}"
    fun background(background: Background) = "settings.background.${background.name}"
    fun photo(name: String) = "settings.photo.$name"
    fun option(label: String) = "settings.option.$label"
}

/** A sheet over the whole screen; it calls `close` when it is done. */
internal typealias SheetContent = @Composable (close: () -> Unit) -> Unit

/** Opens a sheet over the whole screen; focus returns to `origin` when it closes. */
internal typealias OpenSheet = (origin: FocusRequester, content: SheetContent) -> Unit

/** The space between a panel's groups of rows. */
internal val PanelGap = SettingsScreenTokens.PanelGap

/**
 * Where the rows begin, and what stays free above and under the focused one as a long section scrolls: above, as much as
 * the first row has at the top, with the section's name and description, so that the way back to it goes all the way.
 */
private val PanelTop = SettingsScreenTokens.Top

/**
 * What a section filled in from outside the screen gets: the target of →, the last row, for ↑ from the first, and the
 * sheet opener.
 */
class SectionScope internal constructor(
    val firstRow: FocusRequester,
    val lastRow: FocusRequester,
    internal val openSheet: OpenSheet,
)

private class OpenedSheet(val origin: FocusRequester, val content: SheetContent)

private class SidebarEntry(val section: SettingsSection, @DrawableRes val icon: Int, @StringRes val label: Int, val tones: AppColorScheme)

private val SidebarSections = listOf(
    SidebarEntry(SettingsSection.HOME, DsR.drawable.ic_set_ui_home, R.string.settings_section_home, AppColorScheme.Own),
    SidebarEntry(SettingsSection.BACKGROUND, DsR.drawable.ic_set_ui_sparkle, R.string.settings_section_background, AppColorScheme(Hue(-0.1126f, 0.065f))),
    SidebarEntry(SettingsSection.ICONS, DsR.drawable.ic_set_ui_apps, R.string.settings_section_icons, AppColorScheme(Hue(0.0181f, 0.1287f))),
    SidebarEntry(SettingsSection.SCREENSAVER, DsR.drawable.ic_set_ui_image, R.string.settings_section_screensaver, AppColorScheme(Hue(-0.0727f, -0.1078f))),
    SidebarEntry(SettingsSection.ABOUT, DsR.drawable.ic_set_ui_info, R.string.settings_section_about, AppColorScheme(Hue(0.1158f, 0.059f))),
)

internal val SettingsSection.tones: AppColorScheme get() = SidebarSections.first { it.section == this }.tones

/**
 * Where focus is: in the panel (for Back), and on which section's sidebar item (so that a section
 * set from outside moves focus there). Plain fields, as nothing draws from them.
 */
private class FocusArea {
    var inPanel = false
    var sidebarSection: SettingsSection? = null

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
 * [screensaver] draws the Screensaver panel; its first focusable row takes [SectionScope.firstRow].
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
    screensaver: @Composable SectionScope.() -> Unit,
) {
    val entries = SidebarSections.filter { it.section != SettingsSection.BACKGROUND || state.settings.homeStyle == HomeStyle.BLOCKS }
    if (entries.none { it.section == section }) {
        LaunchedEffect(Unit) { onSection(SettingsSection.HOME) }
        return
    }
    val sidebar = remember { SettingsSection.entries.associateWith { FocusRequester() } }
    val deviceSettings = remember { FocusRequester() }
    // Every section's first focusable row takes the one, and its last the other.
    val firstRow = remember { FocusRequester() }
    val lastRow = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val area = remember { FocusArea() }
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
        if (area.sidebarSection != section) sidebar.getValue(section).requestFocus()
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
            when (section) {
                SettingsSection.HOME ->
                    SectionHome(
                        state.settings, state.homeCount, firstRow, lastRow, onUpdate, openSheet, state.usageAccess, onAllowUsage,
                    )
                SettingsSection.BACKGROUND ->
                    SectionBackground(
                        state.settings, firstRow, lastRow, onUpdate, openSheet, state.photos, photoActions,
                    )
                SettingsSection.ICONS ->
                    SectionIcons(
                        state.settings, state.iconPacks, state.iconPreview, state.packUpdate, firstRow, lastRow,
                        onUpdate, onOpenPack, openSheet,
                    )
                SettingsSection.SCREENSAVER -> SectionScope(firstRow, lastRow, openSheet).screensaver()
                SettingsSection.ABOUT ->
                    SectionAbout(
                        state.about, state.settings, state.update, updateActions, firstRow, lastRow, onUpdate, openSheet,
                    )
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

/** A row of previews: ↑ and ↓ come in on the [selected] one, not on the nearest. */
@Composable
internal fun PreviewRow(selected: FocusRequester, content: @Composable RowScope.() -> Unit) = Row(
    Modifier
        .focusProperties {
            onEnter = { if (requestedFocusDirection == FocusDirection.Up || requestedFocusDirection == FocusDirection.Down) selected.requestFocus() }
        }
        .focusGroup(),
    content = content,
)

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
