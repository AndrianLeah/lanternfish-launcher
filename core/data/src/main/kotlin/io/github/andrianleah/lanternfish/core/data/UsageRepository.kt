package io.github.andrianleah.lanternfish.core.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** [UsageStatsSource] from the system's usage stats, which need usage access: the user gives it in Android's settings. */
class UsageRepository @Inject constructor(@ApplicationContext private val context: Context) : UsageStatsSource {
    override suspend fun lastUsed(): Map<String, Long> = withContext(Dispatchers.IO) {
        if (!hasAccess()) return@withContext emptyMap()
        try {
            val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            manager.queryAndAggregateUsageStats(now - TimeUnit.DAYS.toMillis(30), now)
                .filterValues { it.lastTimeUsed > 0 }
                .mapValues { it.value.lastTimeUsed }
        } catch (_: SecurityException) {
            emptyMap()
        }
    }

    override fun hasAccess(): Boolean = try {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
    } catch (_: SecurityException) {
        false
    }
}
