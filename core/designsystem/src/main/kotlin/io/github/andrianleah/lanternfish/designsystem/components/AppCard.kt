package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColors
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R

private val CardShape = RoundedCornerShape(40.dp)

/** A card's sizes, for keeping the open one whole on screen before it has finished opening. */
val AppCardOpenWidth = 640.dp
val AppCardClosedWidth = 172.dp
val AppCardHeight = 360.dp

/**
 * An app on the home row: a narrow icon at rest that opens into a wide coloured card on focus, its name on two lines
 * at most.
 * [expanded] keeps it open without focus, as the home does for its current card while focus is in
 * the toolbar or the card's menu. The icon's circle morphs into the Material 3 Expressive shape that [shapeKey] picks.
 * With [openWithFocus] false, only [expanded] and [moving] open it.
 */
@Composable
fun AppCard(
    name: String,
    lastUsed: String?,
    icon: IconSource,
    colors: AppColors,
    moving: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    shapeKey: String = name,
    openWithFocus: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // A row of cards passes openWithFocus = false and drives [expanded] from one state, so the card closing and the one
    // opening start on the same frame: two focus states can arrive a frame apart, and the row would jump.
    val open = (openWithFocus && focused) || moving || expanded

    // No overshoot: the card after a closing one rides its edge, and a bounce would make the row wobble.
    val width by animateDpAsState(if (open) AppCardOpenWidth else AppCardClosedWidth, LauncherMotion.settle(), label = "width")
    val shapeSize by animateDpAsState(if (open) 200.dp else 104.dp, LauncherMotion.spring(), label = "shapeSize")
    val morph = remember(shapeKey) { IconShapes.morphFor(shapeKey) }
    val shapeProgress by animateFloatAsState(if (open) 1f else 0f, LauncherMotion.settle(), label = "shapeProgress")
    val shapeX by animateDpAsState(if (open) 52.dp else 34.dp, LauncherMotion.spring(), label = "shapeX")
    val shapeY by animateDpAsState(if (open) 80.dp else 128.dp, LauncherMotion.spring(), label = "shapeY")
    val glyphSize by animateDpAsState(if (open) 104.dp else 56.dp, LauncherMotion.spring(), label = "glyphSize")
    val glyphX by animateDpAsState(if (open) 100.dp else 58.dp, LauncherMotion.spring(), label = "glyphX")
    val glyphY by animateDpAsState(if (open) 128.dp else 152.dp, LauncherMotion.spring(), label = "glyphY")
    val fade = tween<androidx.compose.ui.graphics.Color>(LauncherMotion.COLOR_FADE_MS)
    val shapeColor by animateColorAsState(if (open) colors.shape else LauncherColors.SurfaceShape, fade, label = "shape")
    val glyphColor by animateColorAsState(if (open) colors.onShape else LauncherColors.ContentIcon, fade, label = "glyph")

    var card = modifier.semantics { contentDescription = name }.width(width).height(AppCardHeight)
    if (moving) {
        card = card
            .dropShadow(CardShape, Shadow(radius = 56.dp, color = colors.brand))
            .border(3.dp, colors.shape, CardShape)
    }
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = CardShape,
        container = if (open) colors.container else LauncherColors.SurfaceContainer,
        content = colors.text,
        interactionSource = interaction,
        modifier = card,
    ) {
        Box(
            Modifier
                .offset(shapeX, shapeY)
                .size(shapeSize)
                .background(shapeColor, MorphShape(morph, shapeProgress)),
        )
        AppIcon(icon, glyphSize, glyphColor, shapeColor, Modifier.offset(glyphX, glyphY))
        if (open) {
            val secondary = when {
                moving -> stringResource(R.string.app_card_moving)
                lastUsed != null -> stringResource(R.string.app_card_last_used, lastUsed)
                else -> null
            }
            // The name takes two lines at most, and the block is centred on the icon's shape.
            Column(
                Modifier.offset(x = 290.dp).width(330.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = name,
                    color = colors.text,
                    style = LauncherType.AppName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (secondary != null) {
                    Text(
                        text = secondary,
                        color = colors.text,
                        style = LauncherType.Secondary,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
            }
        }
    }
}
