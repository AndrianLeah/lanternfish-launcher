package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DreamLifecycleOwnerTest {
    private val owner = DreamLifecycleOwner()

    private fun start() {
        owner.handle(Lifecycle.Event.ON_CREATE)
        owner.handle(Lifecycle.Event.ON_START)
        owner.handle(Lifecycle.Event.ON_RESUME)
    }

    @Test
    fun normalOrderEndsDestroyed() {
        start()
        assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
        owner.handle(Lifecycle.Event.ON_PAUSE)
        owner.handle(Lifecycle.Event.ON_STOP)
        assertEquals(Lifecycle.State.CREATED, owner.lifecycle.currentState)
        owner.handle(Lifecycle.Event.ON_DESTROY)
        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
    }

    @Test
    fun eventsAfterDestroyAreIgnored() {
        start()
        // API 30: the window detaches before the dream reports it stopped.
        owner.handle(Lifecycle.Event.ON_DESTROY)
        owner.handle(Lifecycle.Event.ON_PAUSE)
        owner.handle(Lifecycle.Event.ON_STOP)
        owner.handle(Lifecycle.Event.ON_DESTROY)
        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
    }
}
