package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UsageRepositoryTest {
    @Test
    fun usageEmptyWithoutPermission() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertTrue(UsageRepository(context).lastUsed().isEmpty())
    }
}
