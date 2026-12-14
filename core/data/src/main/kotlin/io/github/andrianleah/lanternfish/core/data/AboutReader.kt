package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Reads [AboutInfo] from the package manager and the file system, on the IO dispatcher. */
class AboutReader @Inject constructor(@ApplicationContext private val context: Context) : DeviceInfo {
    override suspend fun read(installedApps: Int): AboutInfo = withContext(Dispatchers.IO) {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val stat = StatFs(Environment.getDataDirectory().path)
        AboutInfo(
            versionName = info.versionName.orEmpty(),
            updated = Instant.ofEpochMilli(info.lastUpdateTime).atZone(ZoneId.systemDefault()).toLocalDate(),
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            freeBytes = stat.availableBytes,
            totalBytes = stat.totalBytes,
            installedApps = installedApps,
        )
    }
}
