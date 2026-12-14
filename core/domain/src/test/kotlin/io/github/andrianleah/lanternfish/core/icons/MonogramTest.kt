package io.github.andrianleah.lanternfish.core.icons

import java.util.Locale
import org.junit.Test
import org.junit.Assert.assertEquals

class MonogramTest {
    @Test
    fun monogramSkipsSymbols() = assertEquals("9", Monogram.of("  ¡9GAG"))

    @Test
    fun monogramOfEmptyIsQuestionMark() {
        assertEquals("?", Monogram.of(""))
        assertEquals("?", Monogram.of(" !? "))
    }

    @Test
    fun capitalisesInTheGivenLocale() {
        assertEquals("İ", Monogram.of("istanbul", Locale.forLanguageTag("tr")))
        assertEquals("I", Monogram.of("istanbul", Locale.ENGLISH))
    }

    @Test
    fun uppercasesFirstLetter() = assertEquals("Y", Monogram.of("youtube"))
}
