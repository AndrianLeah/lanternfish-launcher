package io.github.andrianleah.lanternfish.core.text

import org.junit.Assert.assertEquals
import java.util.Locale
import org.junit.Test

class ByteTextTest {
    @Test
    fun megabytes() = assertEquals("656 MB", ByteText.format(687_865_856, Locale.ITALIAN))

    @Test
    fun progressHasOneDecimal() {
        assertEquals("2.7 MB", ByteText.megabytes(2_797_072, Locale.US))
        assertEquals("0,0 MB", ByteText.megabytes(0, Locale.ITALIAN))
    }

    @Test
    fun zero() = assertEquals("0 MB", ByteText.format(0, Locale.ITALIAN))

    @Test
    fun wholeGigabytesDropDecimal() = assertEquals("5 GB", ByteText.format(5_368_709_120, Locale.ITALIAN))

    @Test
    fun englishUsesAPoint() = assertEquals("1.5 GB", ByteText.format(1_610_612_736, Locale.US))

    @Test
    fun italianUsesAComma() = assertEquals("1,5 GB", ByteText.format(1_610_612_736, Locale.ITALIAN))

    @Test
    fun belowAGigabyteIsWholeMegabytes() = assertEquals("512 MB", ByteText.format(536_870_912, Locale.US))

    @Test
    fun roundsUpToOneGigabyte() = assertEquals("1 GB", ByteText.format(1_073_217_536, Locale.US))

    @Test
    fun roundsHalfUpToWholeMb() = assertEquals("2 MB", ByteText.format(1_572_864, Locale.ITALIAN))

    @Test
    fun oneGibIsGigabytes() = assertEquals("1 GB", ByteText.format(1_073_741_824, Locale.ITALIAN))

    /** Just under 1 GiB rounds to 1024 MB, which reads as 1 GB. */
    @Test
    fun justUnderOneGibIsGigabytes() = assertEquals("1 GB", ByteText.format(1_073_741_823, Locale.ITALIAN))

    @Test
    fun largestMegabytes() = assertEquals("1023 MB", ByteText.format(1_073_217_535, Locale.ITALIAN))
}
