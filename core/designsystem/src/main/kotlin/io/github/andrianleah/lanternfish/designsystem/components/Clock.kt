package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.overBackground

@Composable
fun Clock(time: String, date: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(ClockTokens.Gap)) {
        Text(time, style = HeroType.Clock, color = LauncherTheme.neutral.onSurface)
        Text(date, style = MaterialTheme.typography.titleMedium.overBackground(), color = ComponentColors.ToolbarIcon)
    }
}
