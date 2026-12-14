package io.github.andrianleah.lanternfish.feature.screensaver

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/** What an activity gives a ComposeView, for a window that has no activity: a dream's. */
class DreamLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun attachTo(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
    }

    fun handle(event: Lifecycle.Event) {
        // On API 30 the window detaches before the dream reports it stopped: nothing follows DESTROYED.
        if (registry.currentState == Lifecycle.State.DESTROYED) return
        // Saved state is restored, from nothing, while the lifecycle is still INITIALIZED.
        if (event == Lifecycle.Event.ON_CREATE && registry.currentState == Lifecycle.State.INITIALIZED) {
            savedState.performRestore(null)
        }
        registry.handleLifecycleEvent(event)
        if (event == Lifecycle.Event.ON_DESTROY) viewModelStore.clear()
    }
}
