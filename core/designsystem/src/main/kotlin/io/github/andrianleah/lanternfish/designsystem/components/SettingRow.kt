package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R
import io.github.andrianleah.lanternfish.designsystem.stateLine
import io.github.andrianleah.lanternfish.designsystem.stateOnMenu
import io.github.andrianleah.lanternfish.designsystem.stateOnTile
import io.github.andrianleah.lanternfish.designsystem.stateTile

enum class RowKind { VALUE, SWITCH, INFO }

private val RowShape = RoundedCornerShape(24.dp)
private val RowPadding = PaddingValues(start = 32.dp, top = 20.dp, end = 28.dp, bottom = 20.dp)

@Composable
fun SettingRow(
    label: String,
    value: String?,
    kind: RowKind,
    checked: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val height = if (kind == RowKind.SWITCH) 76.dp else 74.dp
    if (kind == RowKind.INFO) {
        Row(
            modifier.width(1080.dp).height(height).background(stateTile(false), RowShape).padding(RowPadding),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowTexts(label, value, focused = false)
        }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        shape = RowShape,
        container = stateTile(focused),
        content = stateOnMenu(focused),
        interactionSource = interaction,
        modifier = modifier.width(1080.dp).height(height),
    ) {
        Row(
            Modifier.fillMaxSize().padding(RowPadding),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowTexts(label, value, focused)
            when (kind) {
                RowKind.VALUE -> Icon(
                    ImageVector.vectorResource(R.drawable.ic_set_ui_chevron),
                    contentDescription = null,
                    tint = stateLine(focused),
                    modifier = Modifier.size(28.dp),
                )
                RowKind.SWITCH -> LauncherSwitch(checked, focused)
                RowKind.INFO -> Unit
            }
        }
    }
}

/** The label takes the free width; the value sits right after it. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.RowTexts(label: String, value: String?, focused: Boolean) {
    Text(label, style = LauncherType.Menu, color = stateOnMenu(focused), maxLines = 1, modifier = Modifier.weight(1f))
    if (value != null) Text(value, style = LauncherType.Secondary, color = stateOnTile(focused), maxLines = 1)
}
