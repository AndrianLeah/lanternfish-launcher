package io.github.andrianleah.lanternfish.core.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import io.github.andrianleah.lanternfish.core.testing.testApp
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // Declared in the merged manifest by androidx.core; Robolectric needs it granted.
        shadowOf(context as android.app.Application)
            .grantPermissions("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
    }

    @After fun tearDown() = Dispatchers.resetMain()

    private fun install(pkg: String, category: String) {
        val pm = shadowOf(context.packageManager)
        val info = PackageInfo().apply {
            packageName = pkg
            applicationInfo = ApplicationInfo().apply { packageName = pkg; name = pkg; flags = 0 }
        }
        pm.installPackage(info)
        pm.addActivityIfNotPresent(ComponentName(pkg, "$pkg.Main"))
        pm.addIntentFilterForActivity(
            ComponentName(pkg, "$pkg.Main"),
            android.content.IntentFilter(Intent.ACTION_MAIN).apply { addCategory(category) },
        )
    }

    private fun AppRepository.await(predicate: (List<String>) -> Boolean): List<String> = runBlocking {
        withTimeout(5_000) { apps.map { list -> list.map { it.packageName } }.first(predicate) }
    }

    @Test
    fun listsLeanbackAndLauncherApps() {
        install("tv.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        install("phone.app", Intent.CATEGORY_LAUNCHER)
        val repo = AppRepository(context, scope)
        val packages = repo.await { "tv.app" in it && "phone.app" in it }
        assertTrue(packages.toString(), "tv.app" in packages && "phone.app" in packages)
        repo.close()
    }

    @Test
    fun refreshesOnPackageRemoved() {
        install("tv.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        val repo = AppRepository(context, scope)
        repo.await { "tv.app" in it }
        shadowOf(context.packageManager).apply {
            clearIntentFilterForActivity(ComponentName("tv.app", "tv.app.Main"))
            removePackage("tv.app")
        }
        context.sendBroadcast(Intent(Intent.ACTION_PACKAGE_REMOVED, android.net.Uri.parse("package:tv.app")))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue("tv.app" !in repo.await { "tv.app" !in it })
        repo.close()
    }

    @Test
    fun refreshesWhenExternalAppsComeAndGo() {
        install("sd.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        val repo = AppRepository(context, scope)
        repo.await { "sd.app" in it }
        shadowOf(context.packageManager).apply {
            clearIntentFilterForActivity(ComponentName("sd.app", "sd.app.Main"))
            removePackage("sd.app")
        }
        // Sent with a package list and no data URI when the storage holding the apps goes away.
        context.sendBroadcast(
            Intent(Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE)
                .putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, arrayOf("sd.app")),
        )
        shadowOf(android.os.Looper.getMainLooper()).idle()
        repo.await { "sd.app" !in it }

        install("sd.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        context.sendBroadcast(
            Intent(Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE)
                .putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, arrayOf("sd.app")),
        )
        shadowOf(android.os.Looper.getMainLooper()).idle()
        repo.await { "sd.app" in it }
        repo.close()
    }

    /** An update sends two broadcasts at once, and the first one's query may take longer: the newest list stays. */
    @Test
    fun aSlowQueryNeverReplacesTheListOfALaterOne() {
        val queries = AtomicInteger()
        val started = CountDownLatch(1)
        val slow = CountDownLatch(1)
        val repo = AppRepository(context, scope) {
            when (queries.incrementAndGet()) {
                1 -> {
                    started.countDown()
                    slow.await(2, TimeUnit.SECONDS)
                    Listed(listOf(testApp("app.old")), emptySet())
                }
                else -> Listed(listOf(testApp("app.new")), emptySet())
            }
        }
        assertTrue(started.await(5, TimeUnit.SECONDS))
        repo.refresh()
        // Time for a second query beside the first, where there can be one.
        Thread.sleep(200)
        slow.countDown()
        repo.await { "app.new" in it }
        Thread.sleep(200)
        assertEquals(listOf("app.new"), repo.apps.value.map { it.packageName })
        repo.close()
    }

    @Test
    fun localeChangeListsTheAppsAgain() {
        install("tv.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        val repo = AppRepository(context, scope)
        repo.await { "tv.app" in it }
        // Installed with no broadcast: only the locale change can make the repository list it.
        install("new.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        context.sendBroadcast(Intent(Intent.ACTION_LOCALE_CHANGED))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue(repo.await { "new.app" in it }.toString().contains("new.app"))
        repo.close()
    }

    @Test
    fun localeChangePublishesTheDeviceLocale() {
        val original = java.util.Locale.getDefault()
        try {
            val repo = AppRepository(context, scope)
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("sv"))
            context.sendBroadcast(Intent(Intent.ACTION_LOCALE_CHANGED))
            shadowOf(android.os.Looper.getMainLooper()).idle()
            assertEquals("sv", repo.locale.value.language)
            repo.close()
        } finally {
            java.util.Locale.setDefault(original)
        }
    }

    @Test
    fun removalForAnUpdateIsNotAnUninstall() {
        install("tv.app", Intent.CATEGORY_LEANBACK_LAUNCHER)
        val repo = AppRepository(context, scope)
        repo.await { "tv.app" in it }
        // Subscribed before the broadcasts: package events are not kept for later collectors.
        val events = scope.async(start = CoroutineStart.UNDISPATCHED) { repo.packageEvents.take(2).toList() }

        // An update removes the old version first, with EXTRA_REPLACING; an uninstall has none.
        val removed = { replacing: Boolean ->
            Intent(Intent.ACTION_PACKAGE_REMOVED, android.net.Uri.parse("package:tv.app"))
                .putExtra(Intent.EXTRA_REPLACING, replacing)
        }
        context.sendBroadcast(removed(true))
        context.sendBroadcast(removed(false))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(
            listOf(PackageEvent("tv.app", uninstalled = false), PackageEvent("tv.app", uninstalled = true)),
            runBlocking { withTimeout(5_000) { events.await() } },
        )
        repo.close()
    }
}
