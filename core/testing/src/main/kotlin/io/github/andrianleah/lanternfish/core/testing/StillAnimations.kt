package io.github.andrianleah.lanternfish.core.testing

import android.content.Context
import android.provider.Settings

/**
 * Turns the device's animations off, as a user can. For tests that let the main thread run until it has nothing left to
 * do: with shapes that turn for as long as they show, it always has.
 */
fun Context.stillAnimations() {
    Settings.Global.putFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
}
