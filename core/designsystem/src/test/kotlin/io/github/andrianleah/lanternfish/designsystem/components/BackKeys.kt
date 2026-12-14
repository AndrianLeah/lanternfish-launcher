package io.github.andrianleah.lanternfish.designsystem.components

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule

/** Back as an Android 11 remote sends it: the key down and up go through the activity, then to its dispatcher. */
internal fun AndroidComposeTestRule<*, ComponentActivity>.pressBackKey() {
    runOnUiThread {
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
    }
    waitForIdle()
}

/** Back as Android 16 with targetSdk 37 delivers it: only a callback on the activity's dispatcher, no key event. */
internal fun AndroidComposeTestRule<*, ComponentActivity>.pressBackOnDispatcher() {
    runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
    waitForIdle()
}
