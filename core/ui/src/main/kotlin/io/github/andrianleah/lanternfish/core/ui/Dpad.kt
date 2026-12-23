package io.github.andrianleah.lanternfish.core.ui

import androidx.compose.foundation.focusGroup
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key

/** The keys that mean OK: a remote's, and a keyboard's two. */
val OkKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

/** Focus moves made with the D-pad, as opposed to programmatic requests. */
val DpadDirections = setOf(
    FocusDirection.Up,
    FocusDirection.Down,
    FocusDirection.Left,
    FocusDirection.Right,
    FocusDirection.Next,
    FocusDirection.Previous,
)

/** A focus group the D-pad does not leave while it is [closed]; a programmatic request still does. */
fun Modifier.keepsDpadFocus(closed: () -> Boolean = { true }): Modifier =
    focusProperties { onExit = { if (requestedFocusDirection in DpadDirections && closed()) cancelFocusChange() } }.focusGroup()
