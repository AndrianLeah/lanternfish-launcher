package io.github.andrianleah.lanternfish.core.ui

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type

/**
 * Turns the first key repeat of an OK press into "open the menu" and swallows the rest of that
 * press. tv-material starts a long click on that repeat and clicks on release, even when the
 * release lands on another item: without the swallow the release would launch the app or pick the
 * menu's first item. Feed every OK key event of the screen to [handle].
 */
class LongPressOkGate {
    private var swallow = false

    /** Returns true when the event is consumed. [open] runs once per press, if [canOpen]. */
    fun handle(event: KeyEvent, canOpen: Boolean, open: () -> Unit): Boolean =
        handle(event.type == KeyEventType.KeyDown, event.nativeKeyEvent.repeatCount, canOpen, open)

    fun handle(down: Boolean, repeatCount: Int, canOpen: Boolean, open: () -> Unit): Boolean {
        if (down && repeatCount == 0) {
            swallow = false
            return false
        }
        if (swallow) return true
        if (down && canOpen) {
            open()
            swallow = true
            return true
        }
        return false
    }
}
