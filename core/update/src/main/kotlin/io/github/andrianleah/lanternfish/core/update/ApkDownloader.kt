package io.github.andrianleah.lanternfish.core.update

import java.io.File
import java.io.IOException
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Downloads a release's APK into [dir] (the launcher's cache), reporting progress every 256 KB. It is [Download.Done] only
 * when exactly the release's size arrived; anything else deletes what was written: a network failure ends in
 * [Download.Failed], any other exception is rethrown. Then its dex metadata, when it has one: a small file that is
 * only a help, so any problem with it leaves it out and the APK goes on alone.
 */
class ApkDownloader(private val dir: File, private val userAgent: String) : ReleaseDownloader {
    override fun download(release: Release): Flow<Download> = flow {
        dir.mkdirs()
        val file = File(dir, "lanternfish-launcher-${release.version}.apk")
        val total = release.apkSize
        var bytes = 0L
        var nextReport = STEP
        try {
            fetch(release.apkUrl, file) { saved ->
                currentCoroutineContext().ensureActive()
                bytes = saved
                if (bytes >= nextReport) {
                    emit(Download.Progress(bytes, total))
                    nextReport += STEP
                }
            }
            if (bytes == total) {
                emit(Download.Done(file, dexMetadata(release)))
            } else {
                file.delete()
                emit(Download.Failed(bytes, total))
            }
        } catch (e: IOException) {
            file.delete()
            emit(Download.Failed(bytes, total))
        } catch (e: Throwable) {
            // Cancellation, or anything else: no partial file stays, and the exception goes on (Updater turns it into
            // a failed download). Emitting here would hide an exception thrown by the collector.
            file.delete()
            throw e
        }
    }.flowOn(Dispatchers.IO)

    /** Writes what [url] answers to [file]; [onSaved] is told how much there is so far, after every piece. */
    private inline fun fetch(url: String, file: File, onSaved: (bytes: Long) -> Unit) = httpGet(url, userAgent) { connection ->
        if (!connection.succeeded) throw IOException("download answered ${connection.responseCode}")
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(BUFFER)
                var bytes = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    bytes += read
                    onSaved(bytes)
                }
            }
        }
    }

    /**
     * The release's dex metadata, exactly its size and holding only the start-up profile, or null: nothing of it stays
     * then. The APK's signature does not cover this file, so a compiler input in it, such as a vdex, never reaches Android.
     */
    private fun dexMetadata(release: Release): File? {
        val wanted = release.dexMetadata ?: return null
        val file = File(dir, "lanternfish-launcher-${release.version}.dm")
        return try {
            fetch(wanted.url, file) { bytes -> if (bytes > wanted.size) throw IOException("dex metadata larger than ${wanted.size}") }
            if (file.length() == wanted.size && holdsOnlyTheProfile(file)) file else null.also { file.delete() }
        } catch (e: IOException) {
            file.delete()
            null
        }
    }

    /** What the build puts in dex metadata: the profile, and its metadata. A file that is no archive throws. */
    private fun holdsOnlyTheProfile(file: File): Boolean = ZipFile(file).use { zip ->
        val names = zip.entries().asSequence().map { it.name }.toSet()
        PROFILE in names && PROFILE_FILES.containsAll(names)
    }

    /** Deletes APKs and dex metadata left by an earlier run (an install that never started, or the launcher closed mid-download). */
    override fun clean() {
        dir.listFiles()?.filter { it.name.endsWith(".apk") || it.name.endsWith(".dm") }?.forEach { it.delete() }
    }

    private companion object {
        const val BUFFER = 64 * 1024
        const val STEP = 256 * 1024L
        const val PROFILE = "primary.prof"
        val PROFILE_FILES = setOf(PROFILE, "primary.profm")
    }
}
