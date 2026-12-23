package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.data.FolderPlace
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/**
 * The folder photos come from: the [chosen] one, by path, among the [folders] that have pictures, null while they are
 * looked for. Until the launcher is [allowed] to read them, OK asks for that.
 */
@Composable
internal fun PhotoFolderRow(
    chosen: String,
    folders: List<PictureFolder>?,
    allowed: Boolean,
    onAllow: () -> Unit,
    onChoose: (path: String) -> Unit,
    openSheet: OpenSheet,
    modifier: Modifier = Modifier,
) {
    val row = remember { FocusRequester() }
    val label = stringResource(R.string.settings_folder)
    // Read by the open sheet, so that folders found meanwhile come into it.
    val found by rememberUpdatedState(folders)
    SettingRow(
        label = label,
        value = when {
            !allowed -> stringResource(R.string.settings_permission_needed)
            chosen.isEmpty() -> stringResource(R.string.settings_folder_choose)
            else -> {
                val count = folders?.firstOrNull { it.path == chosen }?.count
                if (count == null) folderName(chosen) else "${folderName(chosen)} ($count)"
            }
        },
        kind = RowKind.VALUE,
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_folder),
        onClick = {
            if (!allowed) {
                onAllow()
            } else {
                openSheet(row) { close -> FolderPicker(label, chosen, found, onChoose, close) }
            }
        },
        modifier = modifier.focusRequester(row),
    )
}

/** A path as people read it: no slash at the end, "/" for the storage itself, and "USB" before another volume's. */
private fun folderName(path: String): String {
    val (volume, folder) = FolderPlace.of(path)
    val name = folder.trim('/').ifEmpty { "/" }
    return if (volume == null) name else "USB · $name"
}
