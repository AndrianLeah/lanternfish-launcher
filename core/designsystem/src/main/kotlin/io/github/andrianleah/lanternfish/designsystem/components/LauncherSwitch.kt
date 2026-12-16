package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme
import io.github.andrianleah.lanternfish.designsystem.R

/** A display-only switch: the row around it handles the click. */
@Composable
fun LauncherSwitch(checked: Boolean, focused: Boolean, modifier: Modifier = Modifier) {
    val tones = LocalAppColorScheme.current ?: AppColorScheme.Own
    val fade = tween<Color>(LauncherMotion.COLOR_FADE_MS)
    val track by animateColorAsState(
        when {
            checked -> if (focused) tones.ink else tones.solid
            focused -> tones.solidShape
            else -> LauncherColors.TileShape
        },
        fade,
        label = "track",
    )
    val thumb by animateColorAsState(
        when {
            checked -> if (focused) tones.onLabel else tones.ink
            focused -> tones.label
            else -> LauncherColors.ContentSecondary
        },
        fade,
        label = "thumb",
    )
    val thumbSize by animateDpAsState(if (checked) 48.dp else 36.dp, LauncherMotion.swell(), label = "thumbSize")
    val thumbX by animateDpAsState(if (checked) 50.dp else 13.dp, LauncherMotion.spring(), label = "thumbX")
    val state = stringResource(if (checked) R.string.switch_on else R.string.switch_off)
    Box(
        modifier
            .semantics { stateDescription = state }
            .size(106.dp, 62.dp)
            .background(track, RoundedCornerShape(31.dp)),
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbX.roundToPx(), ((62.dp - thumbSize) / 2).roundToPx()) }
                .size(thumbSize)
                .background(thumb, CircleShape),
        )
    }
}
