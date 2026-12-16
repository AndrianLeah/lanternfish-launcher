package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet
import io.github.andrianleah.lanternfish.designsystem.components.ProgressBar
import io.github.andrianleah.lanternfish.designsystem.components.SheetButton

/** What the Updates sheet asks for. */
class UpdateActions(val check: () -> Unit, val install: () -> Unit, val allow: () -> Unit)

/** The update's state in a few words, as the Updates row and the sheet's first line say it; null before any check. */
@Composable
internal fun updateStatus(state: UpdateState): String? = when (state) {
    UpdateState.NotChecked -> null
    UpdateState.Checking -> stringResource(R.string.updates_checking)
    UpdateState.UpToDate -> stringResource(R.string.updates_up_to_date)
    UpdateState.CheckFailed -> stringResource(R.string.updates_check_failed)
    is UpdateState.Available -> stringResource(R.string.updates_available, state.release.version.toString())
    is UpdateState.Downloading -> stringResource(R.string.updates_downloading, state.release.version.toString())
    is UpdateState.DownloadFailed -> stringResource(R.string.updates_download_failed)
    is UpdateState.NeedsPermission -> stringResource(R.string.updates_allow)
    is UpdateState.Installing -> stringResource(R.string.updates_installing, state.release.version.toString())
    is UpdateState.InstallFailed -> stringResource(R.string.updates_install_failed)
}

/**
 * Updates: the installed version, where its update stands and the one step to take, which changes with [state]. While
 * something runs there is no step: the sheet itself holds the focus, so that Back still closes it.
 */
@Composable
internal fun UpdatesSheet(installed: String, state: UpdateState, actions: UpdateActions, onDismiss: () -> Unit) {
    val step: Pair<String, () -> Unit>? = when (state) {
        UpdateState.NotChecked, UpdateState.UpToDate -> stringResource(R.string.updates_button_check) to actions.check
        UpdateState.CheckFailed -> stringResource(R.string.updates_button_try_again) to actions.check
        is UpdateState.Available -> stringResource(R.string.updates_button_install) to actions.install
        is UpdateState.DownloadFailed, is UpdateState.InstallFailed ->
            stringResource(R.string.updates_button_try_again) to actions.install
        is UpdateState.NeedsPermission -> stringResource(R.string.updates_button_allow) to actions.allow
        UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> null
    }
    PickerSheet(
        title = stringResource(R.string.settings_updates),
        description = stringResource(R.string.updates_installed, installed),
        onDismiss = onDismiss,
    ) {
        val rest = remember { FocusRequester() }
        val button = remember { FocusRequester() }
        // The button comes and goes with the state, and the remote must never lose its place.
        LaunchedEffect(step != null) { if (step != null) button.requestFocus() else rest.requestFocus() }
        SheetRows {
            Column(
                Modifier.padding(bottom = SheetContentTokens.NotesBottom).focusRequester(rest).focusable(step == null),
                verticalArrangement = Arrangement.spacedBy(SheetContentTokens.NotesGap),
            ) {
                updateStatus(state)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelLarge,
                        color = LauncherTheme.neutral.onSurface,
                        modifier = Modifier.testTag(SettingsTags.UPDATE_STATUS),
                    )
                }
                UpdateDetails(state)
            }
            if (state is UpdateState.Downloading) {
                ProgressBar(if (state.total > 0) state.bytes.toFloat() / state.total else 0f)
            }
            step?.let { (label, onClick) ->
                SheetButton(label, onClick, Modifier.focusRequester(button).testTag(SettingsTags.UPDATE_STEP))
            }
        }
    }
}

/** What the state means, or what the new version brings. */
@Composable
private fun UpdateDetails(state: UpdateState) {
    val text = rememberLocalizedText()
    when (state) {
        UpdateState.NotChecked, UpdateState.UpToDate -> Detail(stringResource(R.string.updates_up_to_date_details))
        UpdateState.Checking -> Unit
        UpdateState.CheckFailed -> Detail(stringResource(R.string.updates_check_failed_details))
        is UpdateState.Available -> if (state.release.notes.isNotEmpty()) {
            Column { state.release.notes.forEach { Note(it) } }
        }
        is UpdateState.Downloading -> Detail(
            stringResource(R.string.updates_downloading_details, text.megabytes(state.bytes), text.megabytes(state.total)),
        )
        is UpdateState.DownloadFailed ->
            Detail(stringResource(R.string.updates_download_failed_details, state.release.version.toString()))
        is UpdateState.NeedsPermission -> Detail(stringResource(R.string.updates_allow_details))
        is UpdateState.Installing -> Detail(stringResource(R.string.updates_installing_details))
        is UpdateState.InstallFailed ->
            Detail(stringResource(R.string.updates_install_failed_details, state.release.version.toString()))
    }
}

@Composable
private fun Detail(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = LauncherTheme.neutral.onSurfaceVariant)

/** One line of the release's notes, its bullet hanging. */
@Composable
private fun Note(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(SheetContentTokens.BulletGap)) {
    Detail("•")
    Detail(text)
}
