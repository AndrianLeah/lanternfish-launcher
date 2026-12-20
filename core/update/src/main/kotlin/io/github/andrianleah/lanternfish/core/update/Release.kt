package io.github.andrianleah.lanternfish.core.update

/**
 * A published release: its version, its notes as short lines, its APK, and the [dexMetadata] for this device's Android,
 * the start-up profile Android compiles the launcher with as it installs it; null where the release has none.
 */
data class Release(
    val version: Version,
    val notes: List<String>,
    val apkUrl: String,
    val apkSize: Long,
    val dexMetadata: ReleaseFile? = null,
)

/** A file of a release, other than its APK. */
data class ReleaseFile(val url: String, val size: Long)

/** The newest published release; null when there is none, or it carries no APK or no plain version. */
fun interface ReleaseSource {
    suspend fun latest(): Release?
}

private const val MAX_NOTES = 6

/** A release body as the lines Updates shows: list items and plain lines, without headings or markers; at most 6. */
fun releaseNotes(body: String?): List<String> = body.orEmpty().lineSequence()
    .map { it.trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") }
    .map { it.removePrefix("- ").removePrefix("* ").trim() }
    .filter { it.isNotEmpty() }
    .take(MAX_NOTES)
    .toList()
