package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme

/** One thing to do on the phone, the [number]th: [text], beside its number on a shape. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReportStep(number: Int, text: String, modifier: Modifier = Modifier) {
    val colors = (LocalAppColorScheme.current ?: AppColorScheme.Own).colors
    val shape = remember { LiveShape(IconShapes.focus.indexOf(MaterialShapes.Cookie9Sided)) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(ReportStepTokens.Gap), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(ReportStepTokens.ShapeSize).drawBehind { with(shape) { drawShape(center, size.minDimension / 2, 0f, colors.secondaryContainer) } },
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = MaterialTheme.typography.labelLargeEmphasized, color = colors.primaryFixed)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, color = LauncherTheme.neutral.onSurface)
    }
}
