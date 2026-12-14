package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet

private val Paragraphs = listOf(
    R.string.licenses_launcher,
    R.string.licenses_system_icons,
    R.string.licenses_fonts,
    R.string.licenses_code,
)

/**
 * Licences: the launcher's own licence, then where the icons, fonts and code come from, as paragraphs
 * in the sheet's Secondary text.
 * Nothing in it takes focus but the sheet itself; Back closes it.
 */
@Composable
internal fun LicensesSheet(onDismiss: () -> Unit) {
    val text = Paragraphs.map { stringResource(it) }.joinToString("\n\n")
    PickerSheet(title = stringResource(R.string.licenses_title), description = text, onDismiss = onDismiss) {}
}
