package io.github.andrianleah.lanternfish.feature.settings

import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.designsystem.components.PhotoOption
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet

private const val COLUMNS = 2

/**
 * A sheet of [photos] to choose one from. The [chosen] one, by name, has focus first; OK chooses and closes, Back
 * closes. Each [thumbnail] loads as its tile comes on screen.
 */
@Composable
internal fun PhotoPicker(
    title: String,
    description: String,
    photos: List<Photo>,
    chosen: String,
    thumbnail: suspend (uri: String) -> ImageBitmap?,
    onChoose: (Photo) -> Unit,
    onDismiss: () -> Unit,
) {
    val first = photos.indexOfFirst { it.name == chosen }.coerceAtLeast(0)
    val grid = rememberLazyGridState()
    val requester = remember { FocusRequester() }
    // The photos may come while the sheet is open already.
    LaunchedEffect(photos.isEmpty()) {
        if (photos.isEmpty()) return@LaunchedEffect
        grid.scrollToItem(first - first % COLUMNS)
        snapshotFlow { grid.layoutInfo.visibleItemsInfo.any { it.index == first } }.first { it }
        requester.requestFocus()
    }
    PickerSheet(title, description, onDismiss) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            state = grid,
            horizontalArrangement = Arrangement.spacedBy(SheetContentTokens.PhotoGap),
            verticalArrangement = Arrangement.spacedBy(SheetContentTokens.PhotoGap),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .focusProperties { onExit = { if (requestedFocusDirection in DpadDirections) cancelFocusChange() } }
                .focusGroup(),
        ) {
            itemsIndexed(photos, key = { _, it -> it.id }) { index, photo ->
                val image by produceState<ImageBitmap?>(null, photo.uri) { value = thumbnail(photo.uri) }
                PhotoOption(
                    name = photo.name,
                    image = image,
                    selected = photo.name == chosen,
                    onClick = {
                        onChoose(photo)
                        onDismiss()
                    },
                    modifier = Modifier
                        .then(if (index == first) Modifier.focusRequester(requester) else Modifier)
                        .testTag(SettingsTags.photo(photo.name)),
                )
            }
        }
    }
}
