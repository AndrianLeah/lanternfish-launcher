package io.github.andrianleah.lanternfish.feature.home

/** Test tags of the home's focusable parts. */
internal object HomeTags {
    const val ADD = "home.add"
    const val ALL_APPS = "home.allApps"
    const val SETTINGS = "home.settings"
    const val MENU = "home.menu"
    const val STAGE_NAME = "home.stage.name"
    const val STAGE_DETAIL = "home.stage.detail"
    const val MENU_MOVE = "home.menu.move"
    const val MENU_SIZE = "home.menu.size"
    const val MENU_REMOVE = "home.menu.remove"
    const val MENU_INFO = "home.menu.info"
    fun card(packageName: String) = "home.card.$packageName"
}
