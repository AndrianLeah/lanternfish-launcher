package io.github.andrianleah.lanternfish.core.update

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import javax.inject.Inject

/** The versions on this device ([PackageVersions] is the real one). */
interface InstalledVersions {
    fun launcher(): Version

    /** Lanternfish Icon Pack's version; null while it isn't installed. */
    fun pack(): Version?
}

/** [InstalledVersions] from the package manager. */
class PackageVersions @Inject constructor(@ApplicationContext private val context: Context) : InstalledVersions {
    override fun launcher(): Version = version(context.packageName) ?: Oldest

    override fun pack(): Version? = version(LauncherSettings.DEFAULT_ICON_PACK)

    /** [pkg]'s version, null when it isn't installed. A name that is no plain version, as a local build's, is the oldest. */
    private fun version(pkg: String): Version? = try {
        context.packageManager.getPackageInfo(pkg, 0).versionName?.let(Version::parse) ?: Oldest
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    private companion object {
        val Oldest = Version(0, 0, 0)
    }
}
