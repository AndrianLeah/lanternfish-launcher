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
fun AmbientClock(time: String, date: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(time, style = LauncherType.AmbientClock, color = LauncherColors.ContentPrimary)
        Text(date, style = LauncherType.Date, color = LauncherColors.ContentSecondary)
    }
}
