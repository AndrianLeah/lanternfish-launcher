package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.icons.IconSource

@Composable
fun AppIcon(source: IconSource, size: Dp, glyphColor: Color, backColor: Color, modifier: Modifier = Modifier) {
    when (source) {
        is IconSource.Glyph -> Image(
            painter = rememberVectorPainter(source.vector),
            contentDescription = null,
            modifier = modifier.size(size),
            colorFilter = ColorFilter.tint(glyphColor),
        )
        is IconSource.Picture -> Image(
            bitmap = source.bitmap,
            contentDescription = null,
            modifier = modifier.size(size).clip(CircleShape),
        )
        is IconSource.Letter -> Box(
            modifier = modifier.size(size).clip(CircleShape).background(glyphColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = source.letter,
                color = backColor,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = (size.value * AppIconTokens.LETTER_SHARE).sp),
            )
        }
    }
}
