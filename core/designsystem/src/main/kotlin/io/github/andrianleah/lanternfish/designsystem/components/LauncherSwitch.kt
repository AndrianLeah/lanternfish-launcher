package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme
import io.github.andrianleah.lanternfish.designsystem.R

/** A display-only switch: the row around it handles the click. */
@Composable
fun LauncherSwitch(checked: Boolean, focused: Boolean, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current ?: AppColorScheme.Own
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Color>()
    val track by animateColorAsState(
        when {
            checked -> if (focused) scheme.colors.onPrimary else scheme.colors.primary
            focused -> scheme.shapeInFocus
            else -> LauncherTheme.neutral.surfaceContainerHighest
        },
        fade,
        label = "track",
    )
    val thumb by animateColorAsState(
        when {
            checked -> if (focused) scheme.colors.onSecondaryContainer else scheme.colors.onPrimary
            focused -> scheme.colors.secondaryContainer
            else -> LauncherTheme.neutral.onSurfaceVariant
        },
        fade,
        label = "thumb",
    )
    val thumbSize by animateDpAsState(if (checked) SwitchTokens.ThumbOn else SwitchTokens.ThumbOff, LauncherMotion.swell(), label = "thumbSize")
    val thumbX by animateDpAsState(if (checked) SwitchTokens.ThumbOnX else SwitchTokens.ThumbOffX, motion.defaultSpatialSpec(), label = "thumbX")
    val state = stringResource(if (checked) R.string.switch_on else R.string.switch_off)
    Box(
        modifier
            .semantics { stateDescription = state }
            .size(SwitchTokens.Width, SwitchTokens.Height)
            .background(track, RoundedCornerShape(SwitchTokens.Corner)),
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbX.roundToPx(), ((SwitchTokens.Height - thumbSize) / 2).roundToPx()) }
                .size(thumbSize)
                .background(thumb, CircleShape),
        )
    }
}
