package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.text.LastUsed
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.components.IconSource

/** An app on the home row, ready to draw: [lastUsed] is when it was used, or null to hide it; the row writes it in the language shown. */
data class HomeCard(
    val packageName: String,
    val label: String,
    val icon: IconSource,
    val tones: AppColorScheme,
    val brand: Argb?,
    val lastUsed: LastUsed?,
)
