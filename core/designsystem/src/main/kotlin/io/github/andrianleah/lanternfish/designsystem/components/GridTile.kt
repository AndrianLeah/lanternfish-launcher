package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.stateLine
import io.github.andrianleah.lanternfish.designsystem.stateOnTile
import io.github.andrianleah.lanternfish.designsystem.stateTile

@Composable
fun GridTile(
    label: String,
    icon: IconSource,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = RoundedCornerShape(28.dp),
        container = stateTile(focused),
        content = stateOnTile(focused),
        interactionSource = interaction,
        modifier = modifier.size(204.dp, 196.dp),
    ) {
        Column(
            Modifier.fillMaxSize().padding(PaddingValues(start = 12.dp, top = 34.dp, end = 12.dp, bottom = 24.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(icon, 64.dp, stateLine(focused), stateTile(focused))
            Text(
                label,
                style = LauncherType.Tile,
                color = stateOnTile(focused),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
