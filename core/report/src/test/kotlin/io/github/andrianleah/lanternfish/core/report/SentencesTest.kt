package io.github.andrianleah.lanternfish.core.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What an error says of itself stays only where Android writes it about code alone. */
class SentencesTest {
    private fun stays(message: String) = assertEquals(message, sentence(message))

    @Test
    fun aNullReferenceSaysWhichMethodOrField() {
        stays("Attempt to invoke virtual method 'java.lang.String com.example.Card.title()' on a null object reference")
        stays("Attempt to invoke interface method 'void java.util.List.add(int, java.lang.Object[])' on a null object reference")
        stays("Attempt to read from field 'int com.example.Card\$Look.width' on a null object reference")
        stays("Attempt to write to field 'long[] com.example.Card.times' on a null object reference")
        stays("Attempt to get length of null array")
        stays("Attempt to read from null array")
    }

    @Test
    fun aNullReferenceInNewerAndroidAlsoSaysWhere() = stays(
        "Attempt to read from field 'int com.example.Card.width' on a null object reference in method 'void com.example.Row.draw(float)'",
    )

    @Test
    fun anIndexSaysWhichAndOfHowMany() {
        stays("Index: 5, Size: 3")
        stays("Index 5 out of bounds for length 3")
        stays("length=3; index=5")
        stays("length=3; index=-1")
        stays("fromIndex: 4 > toIndex: 2")
        stays("toIndex = 9")
    }

    @Test
    fun aClassThatIsAnotherSaysWhichTwo() {
        stays("java.lang.Integer cannot be cast to java.lang.String")
        stays("com.example.Card\$Look cannot be cast to kotlin.jvm.functions.Function0")
        stays("k9 cannot be cast to zn0")
        stays("java.lang.Integer cannot be cast to a")
    }

    @Test
    fun noMemoryLeftSaysHowMuchWasAskedFor() {
        stays("Failed to allocate a 8294412 byte allocation with 2097152 free bytes and 3MB until OOM")
        stays(
            "Failed to allocate a 24 byte allocation with 1048 free bytes and 1048B until OOM, target footprint 201326592, " +
                "growth limit 201326592",
        )
        stays("pthread_create (1040KB stack) failed: Try again")
    }

    @Test
    fun whatKotlinSaysOfItsOwnNamesStays() {
        stays("lateinit property navigator has not been initialized")
        stays("Parameter specified as non-null is null: method com.example.Card.show, parameter title")
    }

    @Test
    fun aMissingMethodSaysWhichWithoutTheFolderItLookedIn() = assertEquals("No virtual method show(I)V in class Lcom/example/Card; or its super classes", sentence(
            "No virtual method show(I)V in class Lcom/example/Card; or its super classes (declaration of 'com.example.Card' " +
                "appears in /data/app/~~aGVsbG8=/io.example-d29ybGQ=/base.apk!classes2.dex)",
        ))

    @Test
    fun whateverMayNameAnAppAPhotoAFolderOrAnAddressGoes() {
        val anybodys = listOf(
            "Key \"com.netflix.ninja\" was already used. If you are using LazyColumn/Row please make sure you provide a unique key for each item.",
            "com.netflix.ninja",
            "Unable to find explicit activity class {com.netflix.ninja/com.netflix.ninja.MainActivity}; have you declared this activity in your AndroidManifest.xml?",
            "No Activity found to handle Intent { act=android.intent.action.DELETE dat=package:com.plexapp.android }",
            "Permission Denial: starting Intent { cmp=org.jellyfin.androidtv/.ui.startup.StartupActivity } from ProcessRecord{4f1d2 io.github.andrianleah.lanternfish}",
            "Package com.plexapp.android not found",
            "Can't find banner in com.stremio.one:drawable/banner",
            "Resource ID #0x7f0801a2",
            "content://media/external/images/media/1043",
            "Permission Denial: reading com.android.providers.media.MediaProvider uri content://media/external/images/media from pid=3045, uid=10076 requires android.permission.READ_EXTERNAL_STORAGE",
            "/storage/emulated/0/Pictures/Sardinia 2025/IMG_0001.jpg: open failed: EACCES (Permission denied)",
            "/data/user/0/io.github.andrianleah.lanternfish/files/settings.preferences_pb: open failed: ENOENT (No such file or directory)",
            "Unable to resolve host \"api.github.com\": No address associated with hostname",
            "Failed to connect to homeserver.lan/192.0.2.17:8443",
            "https://github.com/AndrianLeah/lanternfish-launcher/releases/latest",
            "For input string: \"living room\"",
            "Expected BEGIN_OBJECT but was STRING at line 1 column 1 path \$.assets[0].name",
            "java.lang.IllegalStateException: Photo folder Sardinia 2025 is gone",
            "Meine Fotos",
            "\u5bb6\u65cf\u306e\u5199\u771f",
            "",
        )
        anybodys.forEach { assertNull(it, sentence(it)) }
        assertNull(sentence(null))
    }

    @Test
    fun oneThatBeginsAsItMayAndGoesOnGoes() {
        assertNull(sentence("Index: 5, Size: 3 in Sardinia 2025"))
        assertNull(sentence("Attempt to get length of null array\nSardinia 2025"))
        assertNull(sentence("Sardinia 2025: Index: 5, Size: 3"))
        assertNull(sentence("Attempt to invoke virtual method 'summer of 2025' on a null object reference"))
        assertNull(sentence("lateinit property of the summer has not been initialized"))
        assertNull(sentence("beach cannot be cast to rain"))
        assertNull(sentence("k9 cannot be cast to Kai"))
        assertNull(sentence("Index: 123456789012, Size: 3"))
    }
}
