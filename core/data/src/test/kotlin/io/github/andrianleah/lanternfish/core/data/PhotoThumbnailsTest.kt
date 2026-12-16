package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.util.Size
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhotoThumbnailsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun thumbnailsFollowTheScale() = assertEquals(Size(768, 432), SystemPhotoThumbnails(context, ScreenScale { 2f }).size())

    @Test
    fun thumbnailsAtScaleOneAreAsToday() = assertEquals(Size(384, 216), SystemPhotoThumbnails(context, ScreenScale { 1f }).size())
}
