package io.github.andrianleah.lanternfish.core.text

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

object ByteText {
    private const val MIB = 1024L * 1024L
    private const val MB_PER_GB = 1024L
    private const val GIB = MIB * MB_PER_GB

    /**
     * Whole MB below 1 GB, then GB with one decimal, whose separator is [locale]'s; a size that rounds to 1024 MB
     * already reads as 1 GB.
     */
    fun format(bytes: Long, locale: Locale): String {
        val mb = BigDecimal(bytes).divide(BigDecimal(MIB), 0, RoundingMode.HALF_UP)
        if (mb < BigDecimal(MB_PER_GB)) return "$mb MB"
        val gb = BigDecimal(bytes).divide(BigDecimal(GIB), 1, RoundingMode.HALF_UP)
        val text = if (gb.stripTrailingZeros().scale() <= 0) gb.toBigInteger().toString()
        else gb.toPlainString().replace('.', DecimalFormatSymbols.getInstance(locale).decimalSeparator)
        return "$text GB"
    }

    /** MB with one decimal, whose separator is [locale]'s: for a download's progress, where whole MB barely move. */
    fun megabytes(bytes: Long, locale: Locale): String {
        val mb = BigDecimal(bytes).divide(BigDecimal(MIB), 1, RoundingMode.HALF_UP)
        return "${mb.toPlainString().replace('.', DecimalFormatSymbols.getInstance(locale).decimalSeparator)} MB"
    }
}
