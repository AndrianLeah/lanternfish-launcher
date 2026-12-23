package io.github.andrianleah.lanternfish.core.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** What the package manager lists: the launchable [apps], and the packages with a home of their own. */
internal class Listed(val apps: List<AppEntry>, val homes: Set<String>)

/** [InstalledApps] from the package manager, listed again on every package broadcast; tests replace [list]. */
@Singleton
class AppRepository internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val list: () -> Listed,
) : InstalledApps {
    @Inject constructor(@ApplicationContext context: Context, @ApplicationScope scope: CoroutineScope) :
        this(context, scope, { listApps(context.packageManager) })

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _homePackages = MutableStateFlow<Set<String>>(emptySet())
    override val homeActivityPackages: StateFlow<Set<String>> = _homePackages.asStateFlow()

    private val _locale = MutableStateFlow(Locale.getDefault())
    override val locale: StateFlow<Locale> = _locale.asStateFlow()

    private val _packageEvents = MutableSharedFlow<PackageEvent>(
        extraBufferCapacity = EVENT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val packageEvents: SharedFlow<PackageEvent> = _packageEvents.asSharedFlow()

    /** Asks for the list again. One query runs at a time, and however many asks come during it make one more. */
    private val asks = Channel<Unit>(Channel.CONFLATED)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_LOCALE_CHANGED) _locale.value = Locale.getDefault()
            refresh()
            // The external-storage and locale broadcasts have no data: the apps are listed again, not changed.
            val pkg = intent.data?.schemeSpecificPart ?: return
            val uninstalled = intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            _packageEvents.tryEmit(PackageEvent(pkg, uninstalled))
        }
    }

    init {
        val packages = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        // Apps on storage that mounts late or is taken out, and a new device language: no data scheme.
        val external = IntentFilter().apply {
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE)
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE)
            // The device's language changed: the labels are in another language, and sort differently.
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, packages, ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(context, receiver, external, ContextCompat.RECEIVER_NOT_EXPORTED)
        refresh()
        scope.launch {
            for (ask in asks) {
                val listed = withContext(Dispatchers.Default) { list() }
                _apps.value = listed.apps
                _homePackages.value = listed.homes
            }
        }
    }

    override fun refresh() {
        asks.trySend(Unit)
    }

    fun close() {
        asks.close()
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Never registered, or already gone: nothing to undo.
        }
    }

    private companion object {
        /** Package broadcasts come one or a few at a time; a collector this far behind loses the oldest. */
        const val EVENT_BUFFER = 64
    }
}

/** The TV apps, then the phone apps that have no TV entry of their own. */
private fun listApps(pm: PackageManager): Listed {
    val leanback = pm.activities(Intent.CATEGORY_LEANBACK_LAUNCHER)
    val leanbackPackages = leanback.mapTo(HashSet()) { it.activityInfo.packageName }
    val phone = pm.activities(Intent.CATEGORY_LAUNCHER).filter { it.activityInfo.packageName !in leanbackPackages }
    return Listed(
        apps = (leanback + phone).map { it.toEntry(pm) },
        homes = pm.activities(Intent.CATEGORY_HOME).mapTo(HashSet()) { it.activityInfo.packageName },
    )
}

private fun PackageManager.activities(category: String): List<ResolveInfo> =
    queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)

private fun ResolveInfo.toEntry(pm: PackageManager): AppEntry {
    val flags = activityInfo.applicationInfo.flags
    return AppEntry(
        packageName = activityInfo.packageName,
        activityName = activityInfo.name,
        label = loadLabel(pm).toString(),
        isSystem = flags and ApplicationInfo.FLAG_SYSTEM != 0,
        isUpdatedSystem = flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0,
    )
}
