package io.github.andrianleah.lanternfish.feature.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.data.CatalogApp

/** Remembers what the screen needs across recompositions without redrawing on change. */
private class AddState {
    var lastAdded: String? = null
    var hadItems = false
}

/**
 * Add to home: [items] are the apps not yet on the home; when there are none because they are [allOnHome], not because
 * the apps are still being read, it says so. OK calls [onAdd]; the caller then
 * drops the app from [items]. Back, or the grid running empty after apps were shown, calls
 * [onBack] with the app added last, or null when none was.
 */
@Composable
fun AddToHomeScreen(
    items: List<CatalogApp>,
    onAdd: (String) -> Unit,
    onBack: (lastAdded: String?) -> Unit,
    allOnHome: Boolean = false,
) {
    val state = remember { AddState() }
    val empty = items.isEmpty()
    LaunchedEffect(empty) {
        if (!empty) state.hadItems = true else if (state.hadItems) onBack(state.lastAdded)
    }
    AppGrid(
        title = stringResource(R.string.apps_add_title),
        subtitle = when {
            !empty -> pluralStringResource(R.plurals.apps_add_subtitle, items.size, items.size)
            allOnHome -> stringResource(R.string.apps_add_none)
            else -> ""
        },
        items = items,
        onClick = {
            state.lastAdded = it.packageName
            onAdd(it.packageName)
        },
        onBack = { onBack(state.lastAdded) },
        clickRemoves = true,
    )
}
