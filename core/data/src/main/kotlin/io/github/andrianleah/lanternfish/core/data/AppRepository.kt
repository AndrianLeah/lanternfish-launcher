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

/** [InstalledApps] from the package manager, listed again on every package broadcast. */
@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
) : InstalledApps {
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
    }

    override fun refresh() {
        scope.launch {
            val (list, homes) = withContext(Dispatchers.Default) { query() to queryHomes() }
            _apps.value = list
            _homePackages.value = homes
        }
    }

    fun close() {
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Never registered, or already gone: nothing to undo.
        }
    }

    private fun query(): List<AppEntry> {
        val pm = context.packageManager
        val leanback = resolve(pm, Intent.CATEGORY_LEANBACK_LAUNCHER)
        val leanbackPackages = leanback.mapTo(HashSet()) { it.activityInfo.packageName }
        val phone = resolve(pm, Intent.CATEGORY_LAUNCHER)
            .filter { it.activityInfo.packageName !in leanbackPackages }
        return (leanback + phone).map { it.toEntry(pm) }
    }

    private fun queryHomes(): Set<String> {
        val pm = context.packageManager
        return resolve(pm, Intent.CATEGORY_HOME).mapTo(HashSet()) { it.activityInfo.packageName }
    }

    private fun resolve(pm: PackageManager, category: String): List<ResolveInfo> =
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)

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

    private companion object {
        /** Package broadcasts come one or a few at a time; a collector this far behind loses the oldest. */
        const val EVENT_BUFFER = 64
    }
}
