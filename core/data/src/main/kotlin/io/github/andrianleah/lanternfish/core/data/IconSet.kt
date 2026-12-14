package io.github.andrianleah.lanternfish.core.data

import android.content.res.AssetManager
import android.content.res.Resources
import io.github.andrianleah.lanternfish.designsystem.R
import org.json.JSONObject

/** The launcher's own interface icons, in the design system's resources and assets. */
object IconSet {
    /** Interface icon name (`ui_settings`) to its vector drawable resource id. */
    fun drawables(res: Resources): Map<String, Int> {
        val names = res.getStringArray(R.array.icon_set_names)
        val typed = res.obtainTypedArray(R.array.icon_set_drawables)
        try {
            return names.indices.associate { names[it] to typed.getResourceId(it, 0) }
        } finally {
            typed.recycle()
        }
    }

    /** The table of system apps: package name to interface icon name, from system_icons.json. */
    fun systemIcons(assets: AssetManager): Map<String, String> {
        val json = assets.open("system_icons.json").bufferedReader().use { JSONObject(it.readText()) }
        return json.keys().asSequence().associateWith { json.getString(it) }
    }
}
