package io.github.andrianleah.lanternfish.core.data

import org.xmlpull.v1.XmlPullParser

object AppFilterParser {
    /** (component, drawable) of every <item>; malformed ones are kept and filtered by IconPackIndex. */
    fun items(parser: XmlPullParser): Sequence<Pair<String, String>> = sequence {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                yield(
                    (parser.getAttributeValue(null, "component") ?: "") to
                        (parser.getAttributeValue(null, "drawable") ?: ""),
                )
            }
            event = parser.next()
        }
    }
}
