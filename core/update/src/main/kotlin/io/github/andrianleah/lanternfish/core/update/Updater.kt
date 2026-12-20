package io.github.andrianleah.lanternfish.core.update

import android.content.pm.PackageInstaller
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Looks for newer releases of the launcher and of its icon pack, and installs the launcher's, one step at a time in
 * [scope], the process's: a download goes on when Settings closes. A failure is a state, never an exception.
 *
 * By itself it checks at most once a day, when the launcher comes to the front and [automatic] allows it, and says
 * nothing unless it finds something. What it found is kept in [store], so an offer survives a restart.
 */
class Updater(
    private val launcherReleases: ReleaseSource,
    private val packReleases: ReleaseSource,
    private val versions: InstalledVersions,
    private val store: UpdateStore,
    private val downloader: ReleaseDownloader,
    private val installer: ApkInstaller,
    private val automatic: suspend () -> Boolean,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) : LauncherUpdates {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.NotChecked)
    override val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _packUpdate = MutableStateFlow<Version?>(null)
    override val packUpdate: StateFlow<Version?> = _packUpdate.asStateFlow()

    private var record = UpdateRecord()
    private var checking: Job? = null
    private var download: Job? = null

    /** The last check that was tried, worked or not: after a failure the next one waits [RETRY_MS]. */
    private var triedAt: Long? = null

    /** Whether the launcher is the app in front. */
    private var inFront = false

    /** The release Android is installing, until it says how that went. */
    private var handed: Release? = null
    private var waiting: Job? = null

    /** Whether the release handed to Android came with its dex metadata. */
    private var handedWithDexMetadata = false

    /**
     * Android refused an install that came with dex metadata: until the launcher starts again, an update installs its
     * APK alone, so a bad profile can never stop an update.
     */
    private var apkAlone = false

    /** Reads what the last run found; every check waits for it. */
    private val loading: Job = scope.launch {
        record = store.load()
        showPackUpdate()
        if (_state.value == UpdateState.NotChecked) _state.value = found()
    }

    init {
        scope.launch {
            installer.events.collect { event ->
                val release = handed ?: return@collect
                when (event) {
                    is InstallEvent.NeedsUser -> when {
                        // Another app came in front meanwhile: the offer waits, instead of Android asking over it.
                        !inFront -> {
                            installer.abandon(event.sessionId)
                            settle(UpdateState.Available(release))
                        }
                        !event.ask() -> settle(UpdateState.InstallFailed(release))
                    }
                    is InstallEvent.Finished -> when (event.status) {
                        // Android replaces the launcher and starts it again.
                        PackageInstaller.STATUS_SUCCESS -> Unit
                        PackageInstaller.STATUS_FAILURE_ABORTED -> settle(UpdateState.Available(release))
                        else -> if (handedWithDexMetadata && !apkAlone) installApkAlone(release) else settle(UpdateState.InstallFailed(release))
                    }
                }
            }
        }
    }

    /** Installs [release] again at once, without its dex metadata: the user asked for it already. */
    private fun installApkAlone(release: Release) {
        apkAlone = true
        settle(UpdateState.Available(release))
        install()
    }

    /** Android is done with the release it had. */
    private fun settle(state: UpdateState) {
        handed = null
        waiting?.cancel()
        _state.value = state
    }

    override fun onResume() {
        inFront = true
        when (val now = _state.value) {
            // Back from "Install unknown apps" with it allowed.
            is UpdateState.NeedsPermission -> if (installer.canInstall()) return install()
            // Confirmed, or left without an answer: Home sends none, and both look the same from here. An install takes
            // seconds, so after a while with no news the offer comes back; a late failure is still told.
            is UpdateState.Installing -> {
                waiting?.cancel()
                waiting = scope.launch {
                    delay(ANSWER_MS)
                    if (_state.value is UpdateState.Installing) _state.value = UpdateState.Available(now.release)
                }
            }
            else -> Unit
        }
        scope.launch {
            loading.join()
            // The pack may have updated itself meanwhile.
            showPackUpdate()
            // The setting comes from the store, so no request goes out before it is known. It is read first: the rest
            // must still hold when the check starts.
            if (automatic() && !busy() && checking?.isActive != true && due()) startCheck(asked = false)
        }
    }

    override fun onPause() {
        inFront = false
    }

    override fun check() {
        if (busy() || _state.value == UpdateState.Checking) return
        _state.value = UpdateState.Checking
        startCheck(asked = true)
    }

    /** A download or an install runs: a check would take its place. */
    private fun busy(): Boolean = when (_state.value) {
        is UpdateState.Downloading, is UpdateState.Installing -> true
        else -> false
    }

    /** A day after the last check that worked, an hour after one that didn't, or when the clock went back. */
    private fun due(): Boolean {
        val now = clock()
        fun passed(since: Long?, wait: Long) = since == null || now < since || now - since >= wait
        return passed(record.checkedAt, DAY_MS) && passed(triedAt, RETRY_MS)
    }

    /** Asks GitHub for both. Only a check the user [asked] for shows that it runs or failed. */
    private fun startCheck(asked: Boolean) {
        triedAt = clock()
        checking?.cancel()
        checking = scope.launch {
            loading.join()
            val launcher = latest(launcherReleases)
            // The pack's answer is an extra: its failure leaves what was known.
            val pack = if (versions.pack() != null) latest(packReleases).getOrNull()?.version else null
            launcher.onSuccess { release ->
                record = record.copy(checkedAt = clock(), launcher = release, pack = pack ?: record.pack)
                store.save(record)
                showPackUpdate()
            }
            if (busy()) return@launch
            when {
                launcher.isSuccess -> _state.value = found()
                asked -> _state.value = UpdateState.CheckFailed
            }
        }
    }

    private suspend fun latest(source: ReleaseSource): Result<Release?> = try {
        Result.success(source.latest())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** What [record] says now: a stored release counts only while it is newer than what is installed. */
    private fun found(): UpdateState {
        val release = record.launcher?.takeIf { it.version > versions.launcher() }
        return when {
            release != null -> UpdateState.Available(release)
            record.checkedAt != null -> UpdateState.UpToDate
            else -> UpdateState.NotChecked
        }
    }

    private fun showPackUpdate() {
        val installed = versions.pack()
        _packUpdate.value = record.pack?.takeIf { installed != null && it > installed }
    }

    override fun install() {
        val release = when (val now = _state.value) {
            is UpdateState.Available, is UpdateState.DownloadFailed, is UpdateState.NeedsPermission,
            is UpdateState.InstallFailed -> now.release
            else -> null
        } ?: return
        if (!installer.canInstall()) {
            _state.value = UpdateState.NeedsPermission(release)
            return
        }
        handed = null
        waiting?.cancel()
        _state.value = UpdateState.Downloading(release, 0, release.apkSize)
        download?.cancel()
        download = scope.launch {
            var newest = release
            try {
                downloader.clean()
                newest = newest(release)
                collectDownload(newest)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The scope has no handler: an exception here would close the launcher.
                _state.value = UpdateState.DownloadFailed(newest)
            }
        }
    }

    /**
     * The release to download: [offered] may be a day old, and a newer one, or its file made again, may have come
     * since. Without an answer from GitHub, what is known stands.
     */
    private suspend fun newest(offered: Release): Release {
        val latest = latest(launcherReleases).getOrNull()?.takeIf { it.version >= offered.version } ?: return offered
        if (latest != offered) {
            record = record.copy(launcher = latest)
            store.save(record)
            _state.value = UpdateState.Downloading(latest, 0, latest.apkSize)
        }
        return latest
    }

    /** Follows the download to its end and hands the file to Android. */
    private suspend fun collectDownload(release: Release) {
        downloader.download(if (apkAlone) release.copy(dexMetadata = null) else release).collect { step ->
            when (step) {
                is Download.Progress -> _state.value = UpdateState.Downloading(release, step.bytes, step.total)
                is Download.Failed -> _state.value = UpdateState.DownloadFailed(release)
                is Download.Done -> handOver(release, step)
            }
        }
    }

    private suspend fun handOver(release: Release, done: Download.Done) {
        if (!inFront) {
            // Another app is in front: the offer waits, instead of Android asking over it.
            done.file.delete()
            done.dexMetadata?.delete()
            _state.value = UpdateState.Available(release)
            return
        }
        _state.value = UpdateState.Installing(release)
        // Before Android takes over: it ends this process.
        record = record.copy(handedOver = HandedOver(release.version, clock()))
        store.save(record)
        handed = release
        handedWithDexMetadata = done.dexMetadata != null
        when (installer.install(done.file, done.dexMetadata)) {
            // Left alone: an answer may already have arrived.
            InstallResult.Started -> Unit
            InstallResult.NeedsPermission -> settle(UpdateState.NeedsPermission(release))
            is InstallResult.Failed -> settle(UpdateState.InstallFailed(release))
        }
    }

    override suspend fun justUpdated(): Boolean {
        loading.join()
        val handedOver = record.handedOver ?: return false
        record = record.copy(handedOver = null)
        store.save(record)
        return handedOver.version == versions.launcher() && clock() - handedOver.at in 0..CONFIRM_MS
    }

    override fun allowInstalls() = installer.openPermissionSettings()

    companion object {
        const val DAY_MS = 24 * 60 * 60_000L
        const val RETRY_MS = 60 * 60_000L

        /** How long an install with no news from Android still counts as running. */
        const val ANSWER_MS = 20_000L

        /** How long after being handed over an update still counts as just confirmed. */
        const val CONFIRM_MS = 10 * 60_000L
    }
}
