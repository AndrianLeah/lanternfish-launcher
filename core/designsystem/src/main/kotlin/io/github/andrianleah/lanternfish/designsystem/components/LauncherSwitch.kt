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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.R
import io.github.andrianleah.lanternfish.designsystem.SwitchColors

/** A display-only switch: the row around it handles the click. */
@Composable
fun LauncherSwitch(checked: Boolean, focused: Boolean, modifier: Modifier = Modifier) {
    val fade = tween<androidx.compose.ui.graphics.Color>(LauncherMotion.COLOR_FADE_MS)
    val track by animateColorAsState(
        if (checked) SwitchColors.onTrack(focused) else SwitchColors.offTrack(focused),
        fade,
        label = "track",
    )
    val thumb by animateColorAsState(
        if (checked) SwitchColors.onThumb(focused) else SwitchColors.offThumb(focused),
        fade,
        label = "thumb",
    )
    val thumbSize by animateDpAsState(if (checked) 28.dp else 20.dp, LauncherMotion.spring(), label = "thumbSize")
    val thumbX by animateDpAsState(if (checked) 28.dp else 8.dp, LauncherMotion.spring(), label = "thumbX")
    val state = stringResource(if (checked) R.string.switch_on else R.string.switch_off)
    Box(
        modifier
            .semantics { stateDescription = state }
            .size(60.dp, 36.dp)
            .background(track, RoundedCornerShape(18.dp)),
    ) {
        Box(
            Modifier
                .offset(thumbX, (36.dp - thumbSize) / 2)
                .size(thumbSize)
                .background(thumb, CircleShape),
        )
    }
}
