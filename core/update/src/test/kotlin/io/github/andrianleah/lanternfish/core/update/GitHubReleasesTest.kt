package io.github.andrianleah.lanternfish.core.update

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Under Robolectric, so that `org.json` is the real one. */
@RunWith(RobolectricTestRunner::class)
class GitHubReleasesTest {
    private val releases = GitHubReleases("test", "https://x/latest")

    @Test
    fun latestReleaseWithItsApk() {
        val json = """{"tag_name":"v1.1.0","body":"- New icons","assets":[{"name":"lanternfish-launcher.apk","size":1500000,"browser_download_url":"https://x/a.apk"}]}"""
        assertEquals(Release(Version(1, 1, 0), listOf("New icons"), "https://x/a.apk", 1_500_000), releases.parseLatest(200, json))
    }

    @Test
    fun noReleaseYetIsNull() = assertNull(releases.parseLatest(404, ""))

    @Test
    fun releaseWithoutApkOrPlainTagIsNotOffered() {
        assertNull(releases.parseLatest(200, """{"tag_name":"v1.1.0","assets":[]}"""))
        assertNull(releases.parseLatest(200, """{"tag_name":"v1.1.0-beta","assets":[{"name":"a.apk","size":1,"browser_download_url":"u"}]}"""))
    }

    @Test(expected = IOException::class)
    fun otherAnswersThrow() {
        releases.parseLatest(403, "{}")
    }

    private fun asset(name: String, size: Long) = """{"name":"$name","size":$size,"browser_download_url":"https://x/$name"}"""
    private fun json(vararg assets: String) = """{"tag_name":"v1.1.0","body":"","assets":[${assets.joinToString(",")}]}"""
    private val apk = asset("lanternfish-launcher.apk", 1_500_000)
    private fun on(sdk: Int) = GitHubReleases("test", "https://x/latest", sdk)

    @Test
    fun theDexMetadataForTheDevicesAndroidIsPicked() {
        val body = json(apk, asset("lanternfish-launcher-sdk28-30.dm", 40_000), asset("lanternfish-launcher-sdk31.dm", 42_000))
        assertEquals(ReleaseFile("https://x/lanternfish-launcher-sdk28-30.dm", 40_000), on(30).parseLatest(200, body)?.dexMetadata)
        assertEquals(ReleaseFile("https://x/lanternfish-launcher-sdk31.dm", 42_000), on(34).parseLatest(200, body)?.dexMetadata)
    }

    @Test
    fun aReleaseWithoutDexMetadataHasNone() = assertNull(on(30).parseLatest(200, json(apk))?.dexMetadata)

    @Test
    fun aDexMetadataForAnotherAndroidIsIgnored() =
        assertNull(on(30).parseLatest(200, json(apk, asset("lanternfish-launcher-sdk31.dm", 42_000)))?.dexMetadata)

    @Test
    fun aDexMetadataOfNoBytesOrOverAMebibyteIsIgnored() {
        assertNull(on(30).parseLatest(200, json(apk, asset("lanternfish-launcher-sdk28-30.dm", 0)))?.dexMetadata)
        assertNull(on(30).parseLatest(200, json(apk, asset("lanternfish-launcher-sdk28-30.dm", 1_048_577)))?.dexMetadata)
    }
}
