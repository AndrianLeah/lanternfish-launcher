package io.github.andrianleah.lanternfish.core.data

import android.util.Xml
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.StringReader

@RunWith(RobolectricTestRunner::class)
class AppFilterParserTest {
    @Test
    fun appFilterParserReadsItems() {
        val xml = """
            <resources>
              <item component="ComponentInfo{a.b/a.b.Main}" drawable="one" />
              <item component="ComponentInfo{c.d/.Main}" drawable="two" />
              <item drawable="broken" />
            </resources>
        """.trimIndent()
        val parser = Xml.newPullParser().apply { setInput(StringReader(xml)) }
        assertEquals(
            listOf(
                "ComponentInfo{a.b/a.b.Main}" to "one",
                "ComponentInfo{c.d/.Main}" to "two",
                "" to "broken",
            ),
            AppFilterParser.items(parser).toList(),
        )
    }
}
