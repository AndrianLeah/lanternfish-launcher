package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import javax.inject.Inject

/**
 * The resolution chosen last, kept where it can be read at once: a screen that starts before the settings are read, as
 * after Android closed the launcher, is drawn at it from its first frame, and not at 4K for a moment.
 */
interface LastResolution {
    /** The one written last; null when none was. */
    fun read(): RenderResolution?

    fun write(resolution: RenderResolution)

    /** Remembers nothing: a start is drawn at the default resolution until the settings are read. */
    object None : LastResolution {
        override fun read(): RenderResolution? = null

        override fun write(resolution: RenderResolution) = Unit
    }
}

/** [LastResolution] in a small preferences file of its own, read as the process starts. */
class PreferencesLastResolution @Inject constructor(@ApplicationContext context: Context) : LastResolution {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun read(): RenderResolution? =
        prefs.getString(KEY, null)?.let { name -> RenderResolution.entries.firstOrNull { it.name == name } }

    override fun write(resolution: RenderResolution) = prefs.edit().putString(KEY, resolution.name).apply()

    internal companion object {
        const val FILE = "resolution"
        const val KEY = "last"
    }
}
