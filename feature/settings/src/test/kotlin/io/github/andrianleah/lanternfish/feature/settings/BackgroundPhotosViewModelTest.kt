package io.github.andrianleah.lanternfish.feature.settings

import kotlinx.coroutines.test.advanceTimeBy
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.testing.FakePhotos
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class BackgroundPhotosViewModelTest {
    private fun photo(id: Long, name: String) = Photo(id, "content://$id", 1920, 1080, null, name)

    private val photos = FakePhotos(indexed = listOf(photo(1, "b.jpg"), photo(2, "a.jpg"))).apply {
        elsewhere.value = mapOf("DCIM/Camera/" to listOf(photo(9, "me.jpg")))
    }
    private val store = inMemorySettingsStore(LauncherSettings(backgroundFolder = FakePhotos.FOLDER))

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun thePhotosFollowTheChosenFolder() = runTest(UnconfinedTestDispatcher()) {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val vm = BackgroundPhotosViewModel(photos, { null }, StoredSettings(store, backgroundScope))
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(PASSING_MS + 1)
        runCurrent()
        assertEquals(listOf("a.jpg", "b.jpg"), vm.state.value.photos?.map { it.name })
        assertEquals(listOf(PictureFolder("DCIM/Camera/", 1), PictureFolder(FakePhotos.FOLDER, 2)), vm.state.value.folders)

        store.update { it.copy(backgroundFolder = "DCIM/Camera/") }
        advanceTimeBy(PASSING_MS + 1)
        runCurrent()
        assertEquals(listOf("me.jpg"), vm.state.value.photos?.map { it.name })
    }

    @Test
    fun aPermissionAnswerReadsAgain() = runTest(UnconfinedTestDispatcher()) {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        photos.permission.value = false
        val vm = BackgroundPhotosViewModel(photos, { null }, StoredSettings(store, backgroundScope))
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(PASSING_MS + 1)
        runCurrent()
        assertEquals(BackgroundPhotos(allowed = false), vm.state.value)

        photos.permission.value = true
        vm.readAgain()
        advanceTimeBy(PASSING_MS + 1)
        runCurrent()
        assertEquals(2, vm.state.value.photos?.size)
    }
}
