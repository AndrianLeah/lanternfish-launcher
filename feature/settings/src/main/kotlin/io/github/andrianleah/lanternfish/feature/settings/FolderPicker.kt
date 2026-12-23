package io.github.andrianleah.lanternfish.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.data.FolderPlace
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.designsystem.components.ChoiceRow
import io.github.andrianleah.lanternfish.designsystem.components.OpenRow
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet

/**
 * A sheet to browse the [folders] that have pictures, null while they are looked for, as Android TV has no screen to
 * choose a folder. It opens where the [chosen] one is. OK opens a folder with others in it and chooses any other; Back
 * goes up a level, and closes from the top.
 */
@Composable
internal fun FolderPicker(
    title: String,
    chosen: String,
    folders: List<PictureFolder>?,
    onChoose: (path: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val known = folders.orEmpty()
    // The chosen folder stays a choice when it has no pictures left, or none were read yet.
    val tree = FolderTree(
        if (chosen.isEmpty() || known.any { it.path == chosen }) known else known + PictureFolder(chosen, 0),
    )
    // Where the user went, and the folder they came back up from; until then, where the chosen one is.
    var went by remember { mutableStateOf<String?>(null) }
    var cameFrom by remember { mutableStateOf<String?>(null) }
    val level = went ?: if (chosen.isEmpty()) "" else tree.levelOf(chosen)
    val usb = stringResource(R.string.settings_folder_usb)
    fun volumeName(id: String) = if (tree.volumes.size > 1) "$usb $id" else usb
    val rows = tree.rows(level, ::volumeName)
    val waiting = remember { FocusRequester() }

    fun go(to: String, from: String? = null) {
        // The focused row leaves with its level: focus waits here for the next, or it would go under the sheet.
        waiting.requestFocus()
        cameFrom = from
        went = to
    }

    val (volume, folder) = FolderPlace.of(level)
    val inVolume = folder.trim('/')
    PickerSheet(
        title = if (level.isEmpty()) title else inVolume.substringAfterLast('/').ifEmpty { volumeName(volume.orEmpty()) },
        description = when {
            folders == null -> stringResource(R.string.settings_folder_looking)
            rows.isEmpty() -> stringResource(R.string.settings_folder_none)
            volume != null && inVolume.isNotEmpty() -> "${volumeName(volume)} · $inVolume"
            '/' in inVolume -> inVolume
            // At the top, and one level down, where the title is the whole path already.
            else -> stringResource(R.string.settings_folder_description)
        },
        onDismiss = onDismiss,
    ) {
        BackHandler(enabled = level.isNotEmpty()) { go(FolderTree.above(level), from = level) }
        Spacer(Modifier.focusRequester(waiting).focusable())
        ScrollingRows(
            count = rows.size,
            first = rows.indexOfFirst { it.path == (cameFrom ?: chosen) },
            list = level,
            key = { rows[it].path },
        ) { index, modifier ->
            val row = rows[index]
            if (row.opens) {
                OpenRow(
                    label = row.name.orEmpty(),
                    count = row.count,
                    onClick = { go(row.path) },
                    modifier = modifier.testTag(SettingsTags.option(row.name.orEmpty())),
                )
            } else {
                val name = row.name ?: stringResource(R.string.settings_folder_use)
                val label = if (row.count == 0) name else "$name (${row.count})"
                ChoiceRow(
                    label = label,
                    checked = row.path == chosen,
                    onClick = {
                        if (row.path != chosen) onChoose(row.path)
                        onDismiss()
                    },
                    modifier = modifier.testTag(SettingsTags.option(label)),
                )
            }
        }
    }
}
