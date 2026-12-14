package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.LauncherColors

@Composable
fun IconPreview(icon: IconSource, modifier: Modifier = Modifier) {
    Box(
        modifier.size(88.dp).background(LauncherColors.SurfaceShape, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, 44.dp, LauncherColors.ContentIcon, LauncherColors.SurfaceShape)
    }
}
