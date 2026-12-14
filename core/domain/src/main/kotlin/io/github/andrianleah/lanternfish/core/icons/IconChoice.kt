package io.github.andrianleah.lanternfish.core.icons

sealed interface IconChoice {
    /** One of the launcher's own interface icons, by name (`ui_settings`), from its table of system apps. */
    data class SystemIcon(val name: String) : IconChoice

    data class PackIcon(val drawableName: String) : IconChoice

    data object AppIcon : IconChoice

    data class Monogram(val letter: String) : IconChoice
}
