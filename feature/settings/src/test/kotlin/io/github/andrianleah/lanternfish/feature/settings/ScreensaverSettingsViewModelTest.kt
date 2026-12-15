package io.github.andrianleah.lanternfish.feature.settings

import kotlinx.coroutines.test.advanceTimeBy
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakePhotos
import io.github.andrianleah.lanternfish.core.testing.FakeSystemScreensaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

/** The Screensaver section's state over the fakes, on virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreensaverSettingsViewModelTest {
    private val store = ViewModelStore()
    private val photos = FakePhotos(indexed = listOf(photo(1), photo(2), photo(3)))
    private val system = FakeSystemScreensaver(startDelayMs = 300_000L)
    private val appActions = FakeAppActions()
    private val settingsStore = inMemorySettingsStore(LauncherSettings(photoFolder = FakePhotos.FOLDER))

    private fun photo(id: Long) = Photo(id, "content://photo/$id", 1920, 1080, null)

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun test(body: suspend TestScope.(ScreensaverSettingsViewModel) -> Unit) = runTest {
        // The folder and the system's settings are read on the test's scheduler too.
        val io = StandardTestDispatcher(testScheduler)
        val factory = viewModelFactory {
            initializer { ScreensaverSettingsViewModel(photos, system, appActions, StoredSettings(settingsStore, backgroundScope), io) }
        }
        try {
            body(ViewModelProvider(store, factory)[ScreensaverSettingsViewModel::class.java])
        } finally {
            store.clear()
        }
    }

    @Test
    fun photoFolderIsReadyWithZeroUntilTheFirstRead() = test { vm ->
        // Folder keeps its place: Empty would move the rows.
        assertEquals(PhotoFolder.Ready(0), vm.photoFolder.value)
        assertEquals(PhotoFolder.Ready(3), vm.photoFolder.first { it != PhotoFolder.Ready(0) })
    }

    @Test
    fun photoFolderWithoutPermissionNeedsIt() = test { vm ->
        photos.permission.value = false
        assertEquals(PhotoFolder.NoPermission, vm.photoFolder.first { it != PhotoFolder.Ready(0) })
    }

    @Test
    fun photoFolderOfNoPhotosIsEmpty() = test { vm ->
        photos.indexed.value = emptyList()
        assertEquals(PhotoFolder.Empty, vm.photoFolder.first { it != PhotoFolder.Ready(0) })
    }

    @Test
    fun photoFolderUsesFreshPhotos() = test { vm ->
        // Two photos pushed from the PC that MediaStore does not list yet: they count when the section opens.
        photos.pending.value = listOf(photo(4), photo(5))
        assertEquals(PhotoFolder.Ready(5), vm.photoFolder.first { it != PhotoFolder.Ready(0) })
        assertEquals(listOf(FakePhotos.FOLDER), photos.reads)
        assertEquals(1, photos.scans)
    }

    @Test
    fun theFolderIsTheChosenOne() = test { vm ->
        photos.elsewhere.value = mapOf("DCIM/Camera/" to listOf(photo(9)))
        vm.photoFolder.launchIn(backgroundScope)
        vm.folders.launchIn(backgroundScope)
        runCurrent()
        // Looking for them goes through the whole storage: not for a section that focus only passes over.
        assertEquals(null, vm.folders.value)
        advanceTimeBy(PASSING_MS + 1)
        assertEquals(PhotoFolder.Ready(3), vm.photoFolder.value)
        assertEquals(listOf(PictureFolder("DCIM/Camera/", 1), PictureFolder(FakePhotos.FOLDER, 3)), vm.folders.value)

        settingsStore.update { it.copy(photoFolder = "DCIM/Camera/") }
        runCurrent()
        assertEquals(PhotoFolder.Ready(1), vm.photoFolder.value)
    }

    @Test
    fun untilOneIsChosenThereIsNoFolder() = test { vm ->
        settingsStore.update { it.copy(photoFolder = "") }
        vm.photoFolder.launchIn(backgroundScope)
        vm.folders.launchIn(backgroundScope)
        runCurrent()
        // Looking for them goes through the whole storage: not for a section that focus only passes over.
        assertEquals(null, vm.folders.value)
        advanceTimeBy(PASSING_MS + 1)
        assertEquals(PhotoFolder.NotChosen, vm.photoFolder.value)
        assertEquals(listOf(PictureFolder(FakePhotos.FOLDER, 3)), vm.folders.value)
    }

    @Test
    fun aPermissionAnswerReadsTheFolderAgain() = test { vm ->
        photos.permission.value = false
        assertEquals(PhotoFolder.NoPermission, vm.photoFolder.first { it != PhotoFolder.Ready(0) })
        photos.permission.value = true
        vm.readPhotosAgain()
        assertEquals(PhotoFolder.Ready(3), vm.photoFolder.first { it == PhotoFolder.Ready(3) })
    }

    @Test
    fun startDelayAndWriteAccessComeFromTheSystem() = test { vm ->
        assertEquals(300_000L, vm.startDelay.first { it != null })
        assertEquals(true, vm.canWriteSystem.first { it })
    }

    @Test
    fun setStartDelayStoresItAndReadsItAgain() = test { vm ->
        assertEquals(300_000L, vm.startDelay.first { it != null })
        vm.setStartDelay(600_000L)
        assertEquals(600_000L, vm.startDelay.first { it == 600_000L })
        assertEquals(listOf(600_000L), system.writes)
    }

    @Test
    fun withoutWriteAccessTheDelayStaysAsItWas() = test { vm ->
        system.canWrite.value = false
        // Live, as while Screensaver shows: the values are what the view model read, not the ones it starts on.
        vm.startDelay.launchIn(backgroundScope)
        vm.canWriteSystem.launchIn(backgroundScope)
        runCurrent()
        assertEquals(300_000L, vm.startDelay.value)
        assertFalse(vm.canWriteSystem.value)

        vm.setStartDelay(600_000L)
        runCurrent()
        // The system is asked, refuses, and both are read again as they were.
        assertEquals(listOf(600_000L), system.writes)
        assertEquals(300_000L, vm.startDelay.value)
        assertFalse(vm.canWriteSystem.value)
    }

    @Test
    fun startNowSendsTheScreensaverAction() = test { vm ->
        vm.startNow()
        assertEquals(1, appActions.screensaverStarts)
    }
}
