package io.github.andrianleah.lanternfish.feature.screensaver

import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import android.view.ViewGroup
import org.junit.Before
import io.github.andrianleah.lanternfish.core.testing.stillAnimations
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.testing.FakeScreenWatch
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.andrianleah.lanternfish.core.data.AppLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi", application = HiltTestApplication::class)
class ScreensaverActivityTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    @Before fun still() = ApplicationProvider.getApplicationContext<Context>().stillAnimations()

    @BindValue @JvmField
    val screens: ScreenWatch = FakeScreenWatch()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun keyClosesOnTheWayUp() {
        ActivityScenario.launch(ScreensaverActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
                assertFalse(activity.isFinishing)
                activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT))
                assertTrue(activity.isFinishing)
            }
        }
    }

    @Test
    fun upWithoutDownKeepsItOpen() {
        ActivityScenario.launch(ScreensaverActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                // The OK that opened it went down in the launcher; only its up arrives here.
                activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun stoppingClosesIt() {
        ActivityScenario.launch(ScreensaverActivity::class.java).use { scenario ->
            lateinit var activity: ScreensaverActivity
            scenario.onActivity { activity = it }
            // What happens when the system dream starts on top after the screen-off timeout.
            scenario.moveToState(Lifecycle.State.CREATED)
            assertTrue(activity.isFinishing)
        }
    }

    @Test
    fun screensaverActivityAnswersItsAction() {
        // Start now sends this action to the launcher's own package.
        val start = Intent(AppLauncher.ACTION_START_SCREENSAVER).setPackage(context.packageName)
        val resolved = context.packageManager.resolveActivity(start, 0)
        assertEquals(ScreensaverActivity::class.java.name, resolved?.activityInfo?.name)
    }

    @Test
    fun drawsThroughTheFullResolutionHost() {
        ActivityScenario.launch(ScreensaverActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val root = activity.findViewById<ViewGroup>(android.R.id.content)
                assertTrue(root.getChildAt(0) is FullResolutionHost)
            }
        }
    }
}
