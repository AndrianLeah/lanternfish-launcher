package io.github.andrianleah.lanternfish.core.update

import android.content.pm.PackageInstaller
import io.github.andrianleah.lanternfish.core.testing.InMemoryPreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

private const val HOUR = 60 * 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class UpdaterTest {
    private val release = Release(Version(0, 2, 0), listOf("Updates from inside the launcher"), "https://x/a.apk", 600_000)
    private val packRelease = Release(Version(1, 1, 4), emptyList(), "https://x/p.apk", 1)
    private val apk = File.createTempFile("lanternfish-launcher", ".apk").apply { deleteOnExit() }

    private class FakeSource(var latest: Release?, var error: Exception? = null) : ReleaseSource {
        var calls = 0

        /** When set, the answer waits for it. */
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun latest(): Release? {
            calls++
            gate?.await()
            return error?.let { throw it } ?: latest
        }
    }

    private class FakeDownloader(var steps: List<Download>) : ReleaseDownloader {
        var downloads = 0
        var cleans = 0
        var error: Exception? = null

        /** The releases asked for, as the updater passed them. */
        val asked = mutableListOf<Release>()
        override fun download(release: Release): Flow<Download> = flow {
            // A release without its dex metadata gets the APK alone.
            steps.forEach { emit(if (it is Download.Done && release.dexMetadata == null) Download.Done(it.file) else it) }
            error?.let { throw it }
        }.also {
            downloads++
            asked += release
        }
        override fun clean() { cleans++ }
    }

    private class FakeInstaller(var allowed: Boolean) : ApkInstaller {
        val installed = mutableListOf<File>()
        val dexMetadata = mutableListOf<File?>()
        var settingsOpened = 0
        override val events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 4)
        val abandoned = mutableListOf<Int>()
        override fun abandon(sessionId: Int) { abandoned += sessionId }
        suspend fun finish(status: Int) = events.emit(InstallEvent.Finished(status))

        /** An outcome Android sends before `install` has even returned. */
        var fastOutcome: Int? = null
        override fun canInstall() = allowed
        override suspend fun install(apk: File, dexMetadata: File?): InstallResult {
            installed += apk
            this.dexMetadata += dexMetadata
            fastOutcome?.let { finish(it); yield() }
            return InstallResult.Started
        }
        override fun openPermissionSettings() { settingsOpened++ }
    }

    private class FakeVersions(var launcher: Version, var pack: Version?) : InstalledVersions {
        override fun launcher() = launcher
        override fun pack() = pack
    }

    private val source = FakeSource(release)
    private val packSource = FakeSource(packRelease)
    private val versions = FakeVersions(Version(0, 1, 0), Version(1, 1, 3))
    private val preferences = InMemoryPreferences()
    private val downloader = FakeDownloader(listOf(Download.Progress(262_144, 600_000), Download.Done(apk)))
    private val installer = FakeInstaller(allowed = true)
    private var automatic = true

    /** Runs while the updater reads the setting, which takes a moment. */
    private var whileReading: () -> Unit = {}
    private var now = 1_000 * HOUR

    /**
     * The updater on the test's scheduler: a foreground dispatcher, so `advanceUntilIdle` runs its work, under the
     * background scope's job, so its outcome collector stops when the test ends. A second call is a restart: the
     * stored record is all that stays.
     */
    private fun TestScope.updater() = Updater(
        source, packSource, versions, UpdateStore(preferences), downloader, installer, { whileReading(); yield(); automatic },
        CoroutineScope(StandardTestDispatcher(testScheduler) + Job(backgroundScope.coroutineContext[Job])),
        clock = { now },
    )

    /** Every state the updater goes through, from now on. */
    private fun TestScope.record(updater: Updater): List<UpdateState> = mutableListOf<UpdateState>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { updater.state.toList(seen) }
    }

    private fun TestScope.resume(updater: Updater) {
        updater.onResume()
        advanceUntilIdle()
    }

    /** An updater in front that has found [release]. */
    private fun TestScope.offering(): Updater = updater().also {
        resume(it)
        assertEquals(UpdateState.Available(release), it.state.value)
    }

    @Test
    fun askedCheckShowsThatItRuns() = runTest {
        val updater = updater()
        advanceUntilIdle()
        val seen = record(updater)
        updater.check()
        advanceUntilIdle()
        assertEquals(listOf(UpdateState.NotChecked, UpdateState.Checking, UpdateState.Available(release)), seen)
    }

    @Test
    fun sameOrOlderOrNoReleaseIsUpToDate() = runTest {
        val updater = updater()
        for (latest in listOf(release.copy(version = Version(0, 1, 0)), release.copy(version = Version(0, 0, 9)), null)) {
            source.latest = latest
            updater.check()
            advanceUntilIdle()
            assertEquals(UpdateState.UpToDate, updater.state.value)
        }
    }

    @Test
    fun askedCheckThatFailsSaysSo() = runTest {
        source.error = IOException("GitHub answered 403")
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.CheckFailed, updater.state.value)
        source.error = null
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun automaticCheckIsSilent() = runTest {
        val updater = updater()
        advanceUntilIdle()
        val seen = record(updater)
        source.error = IOException("no network")
        resume(updater)
        assertEquals(listOf<UpdateState>(UpdateState.NotChecked), seen)
        source.error = null
        now += HOUR
        resume(updater)
        assertEquals(listOf(UpdateState.NotChecked, UpdateState.Available(release)), seen)
    }

    @Test
    fun checksByItselfOnceADay() = runTest {
        val updater = updater()
        resume(updater)
        assertEquals(1, source.calls)
        now += 24 * HOUR - 1
        resume(updater)
        assertEquals(1, source.calls)
        now += 1
        resume(updater)
        assertEquals(2, source.calls)
    }

    @Test
    fun aRestartDoesNotCheckAgainTheSameDay() = runTest {
        resume(updater())
        now += HOUR
        resume(updater())
        assertEquals(1, source.calls)
    }

    @Test
    fun aFailedCheckWaitsAnHour() = runTest {
        source.error = IOException("no network")
        val updater = updater()
        resume(updater)
        now += HOUR - 1
        resume(updater)
        assertEquals(1, source.calls)
        now += 1
        resume(updater)
        assertEquals(2, source.calls)
    }

    /** A TV can start with its clock in the past, or in the future, until it finds the time. */
    @Test
    fun aClockThatGoesBackDoesNotStopTheChecks() = runTest {
        val updater = updater()
        resume(updater)
        now -= 500 * HOUR
        resume(updater)
        assertEquals(2, source.calls)
    }

    @Test
    fun switchedOffNothingIsAskedByItself() = runTest {
        automatic = false
        val updater = updater()
        resume(updater)
        now += 48 * HOUR
        resume(updater)
        assertEquals(0, source.calls + packSource.calls)
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun anOfferSurvivesARestart() = runTest {
        offering()
        source.error = IOException("no network")
        val again = updater()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), again.state.value)
    }

    @Test
    fun onceInstalledTheStoredReleaseIsNotOffered() = runTest {
        offering()
        versions.launcher = Version(0, 2, 0)
        val again = updater()
        advanceUntilIdle()
        assertEquals(UpdateState.UpToDate, again.state.value)
    }

    @Test
    fun aNewerReleaseReplacesAnIgnoredOffer() = runTest {
        val updater = offering()
        val newer = release.copy(version = Version(0, 3, 0))
        source.latest = newer
        now += 24 * HOUR
        resume(updater)
        assertEquals(UpdateState.Available(newer), updater.state.value)
    }

    @Test
    fun askingWhileAnAutomaticCheckRunsShowsItsResult() = runTest {
        val gate = CompletableDeferred<Unit>()
        source.gate = gate
        val updater = updater()
        resume(updater)
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Checking, updater.state.value)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun theLastResultIsNeverLostToADownload() = runTest {
        val updater = offering()
        now += 24 * HOUR
        val gate = CompletableDeferred<Unit>()
        source.gate = gate
        resume(updater)
        source.gate = null
        downloader.steps = listOf(Download.Progress(262_144, 600_000))
        updater.install()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(UpdateState.Downloading(release, 262_144, 600_000), updater.state.value)
    }

    @Test
    fun installDownloadsThenHandsToAndroid() = runTest {
        val updater = offering()
        val seen = record(updater)
        updater.install()
        advanceUntilIdle()
        assertEquals(
            listOf(
                UpdateState.Available(release),
                UpdateState.Downloading(release, 0, 600_000),
                UpdateState.Downloading(release, 262_144, 600_000),
                UpdateState.Installing(release),
            ),
            seen,
        )
        assertEquals(listOf(apk), installer.installed)
        assertEquals(1, downloader.cleans)
    }

    /** The offer may be a day old: the newest one is installed, with its own size. */
    @Test
    fun installTakesTheNewestRelease() = runTest {
        val updater = offering()
        val newer = release.copy(version = Version(0, 3, 0), apkSize = 700_000)
        source.latest = newer
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.Installing(newer), updater.state.value)
        // The same version with its file made again.
        source.latest = newer.copy(apkSize = 800_000)
        installer.finish(PackageInstaller.STATUS_FAILURE)
        advanceUntilIdle()
        downloader.steps = listOf(Download.Failed(0, 800_000))
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.DownloadFailed(newer.copy(apkSize = 800_000)), updater.state.value)
    }

    @Test
    fun installGoesOnWithoutAnAnswerFromGitHub() = runTest {
        val updater = offering()
        source.error = IOException("GitHub answered 403")
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.Installing(release), updater.state.value)
    }

    @Test
    fun androidNeverAsksOverAnotherApp() = runTest {
        val updater = offering()
        updater.install()
        updater.onPause()
        advanceUntilIdle()
        assertEquals(emptyList<File>(), installer.installed)
        assertFalse(apk.exists())
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun nothingDownloadsWithoutPermission() = runTest {
        installer.allowed = false
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.NeedsPermission(release), updater.state.value)
        assertEquals(0, downloader.downloads)
        updater.allowInstalls()
        assertEquals(1, installer.settingsOpened)
    }

    /** Never allowed, the offer must not stop the checks: the launcher runs for weeks. */
    @Test
    fun aPermissionNeverGivenDoesNotStopTheChecks() = runTest {
        installer.allowed = false
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        val newer = release.copy(version = Version(0, 3, 0))
        source.latest = newer
        now += 24 * HOUR
        resume(updater)
        assertEquals(UpdateState.Available(newer), updater.state.value)
    }

    @Test
    fun permissionAllowedOnReturnStartsTheDownload() = runTest {
        installer.allowed = false
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        updater.onPause()
        resume(updater)
        assertEquals(UpdateState.NeedsPermission(release), updater.state.value)
        installer.allowed = true
        resume(updater)
        assertEquals(UpdateState.Installing(release), updater.state.value)
        assertEquals(1, downloader.downloads)
    }

    @Test
    fun failedDownloadCanBeTriedAgain() = runTest {
        downloader.steps = listOf(Download.Failed(1_000, 600_000))
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.DownloadFailed(release), updater.state.value)
        downloader.steps = listOf(Download.Progress(262_144, 600_000))
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.Downloading(release, 262_144, 600_000), updater.state.value)
        assertEquals(2, downloader.downloads)
    }

    @Test
    fun downloadErrorIsAStateNotACrash() = runTest {
        downloader.steps = listOf(Download.Progress(262_144, 600_000))
        downloader.error = IllegalStateException("not a network error")
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.DownloadFailed(release), updater.state.value)
    }

    @Test
    fun cancelledInstallReturnsToTheOffer() = runTest {
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        installer.finish(PackageInstaller.STATUS_FAILURE_ABORTED)
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun refusedInstallFails() = runTest {
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        installer.finish(PackageInstaller.STATUS_FAILURE)
        advanceUntilIdle()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    @Test
    fun startedDoesNotOverwriteAFastOutcome() = runTest {
        installer.fastOutcome = PackageInstaller.STATUS_FAILURE
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    @Test
    fun resumeWhileInstallingReturnsToTheOffer() = runTest {
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.Installing(release), updater.state.value)
        // Home on the installer's screen sends no outcome: coming back is the only sign.
        updater.onPause()
        resume(updater)
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun thePacksNewerVersionIsShownUntilItIsInstalled() = runTest {
        val updater = updater()
        assertNull(updater.packUpdate.value)
        resume(updater)
        assertEquals(Version(1, 1, 4), updater.packUpdate.value)
        // After a restart too, without asking again.
        val again = updater()
        advanceUntilIdle()
        assertEquals(Version(1, 1, 4), again.packUpdate.value)
        versions.pack = Version(1, 1, 4)
        resume(again)
        assertNull(again.packUpdate.value)
        assertEquals(1, packSource.calls)
    }

    @Test
    fun thePackIsNotAskedForWhenMissing() = runTest {
        versions.pack = null
        val updater = updater()
        resume(updater)
        assertEquals(0, packSource.calls)
        assertNull(updater.packUpdate.value)
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun thePacksFailureLeavesTheLaunchersOffer() = runTest {
        packSource.error = IOException("GitHub answered 500")
        val updater = updater()
        resume(updater)
        assertEquals(UpdateState.Available(release), updater.state.value)
        assertTrue(updater.packUpdate.value == null)
    }

    /** An update is installed, after [wait], over an updater that handed it to Android; what the new version sees. */
    private suspend fun TestScope.afterInstalling(wait: Long, installed: Version = release.version): Updater {
        val updater = offering()
        updater.install()
        advanceUntilIdle()
        now += wait
        versions.launcher = installed
        return updater()
    }

    @Test
    fun theUpdateJustConfirmedIsKnownOnce() = runTest {
        val again = afterInstalling(wait = 60_000)
        assertTrue(again.justUpdated())
        assertFalse(again.justUpdated())
        assertFalse(updater().justUpdated())
    }

    @Test
    fun anUpdateFromElsewhereIsNotTheUsers() = runTest {
        offering()
        versions.launcher = Version(0, 2, 0)
        assertFalse(updater().justUpdated())
    }

    @Test
    fun anotherVersionIsNotTheOneConfirmed() = runTest {
        assertFalse(afterInstalling(wait = 60_000, installed = Version(0, 3, 0)).justUpdated())
    }

    @Test
    fun anUpdateInstalledMuchLaterDoesNotTakeTheScreen() = runTest {
        assertFalse(afterInstalling(wait = 11 * 60_000L).justUpdated())
    }

    /** An updater that has handed [release] to Android and is back in front after its question was answered. */
    private fun TestScope.confirmed(): Updater = offering().also {
        it.install()
        runCurrent()
        assertEquals(UpdateState.Installing(release), it.state.value)
        it.onPause()
        it.onResume()
        runCurrent()
    }

    /** The device's order: the installer's screen closes, the launcher resumes, and only then the install ends. */
    @Test
    fun aFailureAfterTheConfirmationIsTold() = runTest {
        val updater = confirmed()
        // No Install button meanwhile: a second press would start over.
        assertEquals(UpdateState.Installing(release), updater.state.value)
        installer.finish(PackageInstaller.STATUS_FAILURE_STORAGE)
        runCurrent()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    @Test
    fun aLateFailureIsToldEvenOverTheOffer() = runTest {
        val updater = confirmed()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
        installer.finish(PackageInstaller.STATUS_FAILURE_CONFLICT)
        advanceUntilIdle()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    @Test
    fun anOldInstallsAnswerDoesNotTouchANewDownload() = runTest {
        val updater = confirmed()
        advanceUntilIdle()
        downloader.steps = listOf(Download.Progress(262_144, 600_000))
        updater.install()
        advanceUntilIdle()
        installer.finish(PackageInstaller.STATUS_FAILURE_ABORTED)
        advanceUntilIdle()
        assertEquals(UpdateState.Downloading(release, 262_144, 600_000), updater.state.value)
    }

    @Test
    fun androidsQuestionOpensOnlyInFront() = runTest {
        var asked = 0
        val updater = offering()
        updater.install()
        runCurrent()
        installer.events.emit(InstallEvent.NeedsUser(7) { asked++; true })
        runCurrent()
        assertEquals(1, asked)
        assertEquals(UpdateState.Installing(release), updater.state.value)

        // An app button on the remote, just before Android asks.
        updater.onPause()
        installer.events.emit(InstallEvent.NeedsUser(8) { asked++; true })
        runCurrent()
        assertEquals(1, asked)
        assertEquals(listOf(8), installer.abandoned)
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun aQuestionThatCannotOpenIsAFailedInstall() = runTest {
        val updater = offering()
        updater.install()
        runCurrent()
        installer.events.emit(InstallEvent.NeedsUser(7) { false })
        runCurrent()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    /** The user asks while a resume is still reading the setting: their check must not be replaced by a silent one. */
    @Test
    fun anAutomaticCheckNeverReplacesAnAskedOne() = runTest {
        source.error = IOException("no network")
        val updater = updater()
        advanceUntilIdle()
        whileReading = {
            whileReading = {}
            updater.check()
        }
        resume(updater)
        assertEquals(UpdateState.CheckFailed, updater.state.value)
        assertEquals(1, source.calls)
    }

    private val dm = File.createTempFile("lanternfish-launcher", ".dm").apply { deleteOnExit() }
    private val withDm = release.copy(dexMetadata = ReleaseFile("https://x/a-sdk28-30.dm", 4_000))

    /** An updater in front offering a release with dex metadata, handed to Android with it. */
    private fun TestScope.handedWithDexMetadata(): Updater {
        source.latest = withDm
        downloader.steps = listOf(Download.Done(apk, dm))
        val updater = updater()
        resume(updater)
        updater.install()
        advanceUntilIdle()
        assertEquals(listOf<File?>(dm), installer.dexMetadata)
        return updater
    }

    /** Android may refuse a session for its dex metadata: the APK alone is installed at once, without asking again. */
    @Test
    fun aRefusedInstallWithDexMetadataIsRetriedOnceWithoutIt() = runTest {
        val updater = handedWithDexMetadata()
        installer.finish(PackageInstaller.STATUS_FAILURE_INVALID)
        advanceUntilIdle()
        assertEquals(2, downloader.downloads)
        assertNull(downloader.asked.last().dexMetadata)
        assertEquals(listOf<File?>(dm, null), installer.dexMetadata)
        assertEquals(UpdateState.Installing(withDm), updater.state.value)
    }

    @Test
    fun aSecondRefusalEndsInInstallFailed() = runTest {
        val updater = handedWithDexMetadata()
        installer.finish(PackageInstaller.STATUS_FAILURE_INVALID)
        advanceUntilIdle()
        installer.finish(PackageInstaller.STATUS_FAILURE_INVALID)
        advanceUntilIdle()
        assertEquals(2, downloader.downloads)
        assertEquals(UpdateState.InstallFailed(withDm), updater.state.value)
    }

    @Test
    fun anAbortedInstallWithDexMetadataIsNeverRetried() = runTest {
        val updater = handedWithDexMetadata()
        installer.finish(PackageInstaller.STATUS_FAILURE_ABORTED)
        advanceUntilIdle()
        assertEquals(1, downloader.downloads)
        assertEquals(UpdateState.Available(withDm), updater.state.value)
    }
}
