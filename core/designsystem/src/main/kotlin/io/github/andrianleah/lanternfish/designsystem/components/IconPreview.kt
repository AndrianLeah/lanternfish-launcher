package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.andrianleah.lanternfish.core.icons.IconSource
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

@Composable
fun IconPreview(icon: IconSource, modifier: Modifier = Modifier) {
    val disc = LauncherTheme.neutral.surfaceContainerHighest
    Box(
        modifier.size(IconPreviewTokens.Size).background(disc, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, IconPreviewTokens.IconSize, ComponentColors.TileIcon, disc)
    }
}
