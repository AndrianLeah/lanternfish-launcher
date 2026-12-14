package io.github.andrianleah.lanternfish.core.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.uses24Hour

/**
 * Whether the time shows in 24 hours under [format]: for [ClockFormat.AUTO], the device's own setting. It is read on
 * every composition and never remembered, so a clock that recomposes each minute picks up a change made meanwhile.
 */
@Composable
fun clockUses24Hour(format: ClockFormat): Boolean =
    format.uses24Hour(DateFormat.is24HourFormat(LocalContext.current))
