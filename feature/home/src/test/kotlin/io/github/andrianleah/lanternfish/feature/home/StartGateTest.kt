package io.github.andrianleah.lanternfish.feature.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When the start plays its motion: once per boot, or early in a boot whose count cannot be read. */
class StartGateTest {
    private val minute = 60_000L

    @Test fun aNewBootPlays() = assertTrue(StartRule.playsMotion(bootCount = 5, lastPlayedBoot = 4, uptimeMillis = 3 * 60 * minute))

    @Test fun theSameBootDoesNot() = assertFalse(StartRule.playsMotion(bootCount = 5, lastPlayedBoot = 5, uptimeMillis = minute))

    @Test fun aFirstStartPlays() = assertTrue(StartRule.playsMotion(bootCount = 5, lastPlayedBoot = null, uptimeMillis = 3 * 60 * minute))

    @Test fun anUnreadableCountPlaysEarlyInTheBoot() = assertTrue(StartRule.playsMotion(bootCount = null, lastPlayedBoot = 3, uptimeMillis = 9 * minute))

    @Test fun anUnreadableCountDoesNotPlayLater() = assertFalse(StartRule.playsMotion(bootCount = null, lastPlayedBoot = 3, uptimeMillis = 11 * minute))
}
