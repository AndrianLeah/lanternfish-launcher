package io.github.andrianleah.lanternfish.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.Intensity
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.components.BackgroundOption
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import io.github.andrianleah.lanternfish.designsystem.R as DsR

private class BackgroundChoice(val background: Background, @StringRes val label: Int, @DrawableRes val preview: Int)

private val Choices = listOf(
    BackgroundChoice(Background.BLACK, R.string.settings_background_black, DsR.drawable.thumb_black),
    BackgroundChoice(Background.AURORA, R.string.settings_background_aurora, DsR.drawable.thumb_aurora),
    BackgroundChoice(Background.NEBULA, R.string.settings_background_nebula, DsR.drawable.thumb_nebula),
    BackgroundChoice(Background.MATRIX, R.string.settings_background_matrix, DsR.drawable.thumb_matrix),
)

/** Background: the four backgrounds, then the animation's intensity and tint, hidden on Black. */
@Composable
internal fun SectionBackground(
    settings: LauncherSettings,
    firstRow: FocusRequester,
    lastRow: FocusRequester,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
) {
    SettingsPanel(
        title = stringResource(R.string.settings_section_background),
        description = stringResource(R.string.settings_background_description),
    ) {
        Row {
            Choices.forEach { choice ->
                val selected = settings.background == choice.background
                BackgroundOption(
                    label = stringResource(choice.label),
                    preview = painterResource(choice.preview),
                    selected = selected,
                    onClick = { if (!selected) onUpdate { it.copy(background = choice.background) } },
                    // → from the sidebar lands on the selected background.
                    modifier = Modifier
                        .then(if (selected) Modifier.focusRequester(firstRow) else Modifier)
                        .testTag(SettingsTags.background(choice.background)),
                )
            }
        }
        if (settings.background != Background.BLACK) {
            Spacer(Modifier.height(PanelGap))
            PickerRow(
                label = stringResource(R.string.settings_intensity),
                description = stringResource(R.string.settings_intensity_description),
                options = listOf(
                    Intensity.LOW to stringResource(R.string.settings_intensity_low),
                    Intensity.MEDIUM to stringResource(R.string.settings_intensity_medium),
                    Intensity.HIGH to stringResource(R.string.settings_intensity_high),
                ),
                selected = settings.intensity,
                onSelect = { intensity -> onUpdate { it.copy(intensity = intensity) } },
                openSheet = openSheet,
                modifier = Modifier.testTag(SettingsTags.INTENSITY),
            )
            SettingRow(
                label = stringResource(R.string.settings_tint),
                value = null,
                kind = RowKind.SWITCH,
                checked = settings.tintFromApp,
                onClick = { onUpdate { it.copy(tintFromApp = !it.tintFromApp) } },
                modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.TINT),
            )
        }
    }
}
