package io.github.andrianleah.lanternfish.core.update

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.update.di.UpdateModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** After an update: the home comes back when the user asked for it, and the screen is left alone otherwise. */
@HiltAndroidTest
@UninstallModules(UpdateModule::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class UpdatedReceiverTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    private val fake = FakeLauncherUpdates()

    @BindValue @JvmField val updates: LauncherUpdates = fake

    private val context: Application = ApplicationProvider.getApplicationContext()

    private fun launcher(category: String, pkg: String = context.packageName) {
        val activity = ComponentName(pkg, "$pkg.Main")
        val packages = shadowOf(context.packageManager)
        packages.addActivityIfNotPresent(activity)
        packages.addIntentFilterForActivity(
            activity,
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(category)
                addCategory(Intent.CATEGORY_DEFAULT)
            },
        )
    }

    private fun replaced(): Intent? {
        UpdatedReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        shadowOf(Looper.getMainLooper()).idle()
        return shadowOf(context).nextStartedActivity
    }

    @Test
    fun theHomeComesBackAfterAConfirmedUpdate() {
        launcher(Intent.CATEGORY_HOME)
        fake.justUpdated = true
        val started = replaced()
        assertEquals(setOf(Intent.CATEGORY_HOME), started?.categories)
    }

    @Test
    fun asAPlainAppItOpensItself() {
        launcher(Intent.CATEGORY_HOME, pkg = "another.launcher")
        launcher(Intent.CATEGORY_LEANBACK_LAUNCHER)
        fake.justUpdated = true
        assertEquals(context.packageName, replaced()?.component?.packageName)
    }

    @Test
    fun anyOtherUpdateLeavesTheScreenAlone() {
        launcher(Intent.CATEGORY_HOME)
        assertNull(replaced())
    }
}
