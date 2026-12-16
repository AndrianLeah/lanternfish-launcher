package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

@Composable
fun InfoBox(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val neutral = LauncherTheme.neutral
    Row(
        modifier
            .width(SettingRowWidth)
            .background(neutral.surfaceContainer, RoundedCornerShape(InfoBoxTokens.Corner))
            .padding(horizontal = InfoBoxTokens.PaddingHorizontal, vertical = InfoBoxTokens.PaddingVertical),
        horizontalArrangement = Arrangement.spacedBy(InfoBoxTokens.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = neutral.onSurfaceVariant, modifier = Modifier.size(InfoBoxTokens.IconSize))
        Text(text, style = MaterialTheme.typography.bodySmall, color = neutral.onSurfaceVariant)
    }
}
