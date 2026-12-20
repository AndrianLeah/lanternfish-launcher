package io.github.andrianleah.lanternfish.core.update

import android.os.Build
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The latest GitHub release at [url], without a token (60 requests an hour per address). GitHub leaves drafts and pre-releases out of `releases/latest`; a 404 means nothing is published yet.
 * Of its `.dm` files, the one for Android [sdk] comes with it.
 */
class GitHubReleases(
    private val userAgent: String,
    private val url: String,
    private val sdk: Int = Build.VERSION.SDK_INT,
) : ReleaseSource {
    override suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", userAgent)
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            parseLatest(code, body)
        } finally {
            connection.disconnect()
        }
    }

    /** GitHub's answer as a release: null for no release, or one with no APK or no plain version tag. */
    internal fun parseLatest(code: Int, body: String): Release? {
        if (code == 404) return null
        if (code !in 200..299) throw IOException("GitHub answered $code")
        val json = JSONObject(body)
        val version = Version.parse(json.optString("tag_name")) ?: return null
        val assets = json.optJSONArray("assets") ?: return null
        val files = (0 until assets.length()).map { assets.getJSONObject(it) }
        val apk = files.firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
        val notes = if (json.isNull("body")) null else json.optString("body")
        return Release(version, releaseNotes(notes), apk.getString("browser_download_url"), apk.getLong("size"), dexMetadata(files))
    }

    /**
     * The `lanternfish-launcher-sdk<min>[-<max>].dm` asset whose Android range holds [sdk], of a plausible size; none
     * when there is no such file: the APK installs alone.
     */
    private fun dexMetadata(files: List<JSONObject>): ReleaseFile? = files.firstNotNullOfOrNull { file ->
        val range = DM_NAME.matchEntire(file.optString("name")) ?: return@firstNotNullOfOrNull null
        val min = range.groupValues[1].toInt()
        val max = range.groupValues[2].ifEmpty { null }?.toInt() ?: Int.MAX_VALUE
        val size = file.optLong("size")
        if (sdk in min..max && size in 1..MAX_DM_BYTES) ReleaseFile(file.getString("browser_download_url"), size) else null
    }

    private companion object {
        const val TIMEOUT_MS = 15_000
        const val MAX_DM_BYTES = 1L shl 20
        val DM_NAME = Regex("""lanternfish-launcher-sdk(\d+)(?:-(\d+))?\.dm""")
    }
}
