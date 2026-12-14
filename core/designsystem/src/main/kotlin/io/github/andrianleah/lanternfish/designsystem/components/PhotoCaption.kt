package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType

@Composable
fun PhotoCaption(time: String, details: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(time, style = LauncherType.ScreensaverTime, color = LauncherColors.ContentPrimary)
        Text(details, style = LauncherType.Secondary, color = LauncherColors.ContentPrimary)
    }
}
