package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.data.SystemScreensaver
import kotlinx.coroutines.flow.MutableStateFlow

/** [SystemScreensaver] holding the delay in [startDelay]; writes are recorded, and refused without [canWrite]. */
class FakeSystemScreensaver(startDelayMs: Long? = null) : SystemScreensaver {
    val startDelay = MutableStateFlow(startDelayMs)
    val canWrite = MutableStateFlow(true)

    /** Every delay [setStartDelayMs] was given, stored or not. */
    val writes = mutableListOf<Long>()

    override fun canWrite(): Boolean = canWrite.value

    override fun startDelayMs(): Long? = startDelay.value

    override fun setStartDelayMs(ms: Long): Boolean {
        writes += ms
        if (!canWrite.value) return false
        startDelay.value = ms
        return true
    }
}
