package io.github.andrianleah.lanternfish.core.navigation

/** The launcher's screens; the [LauncherNavigator] holds the current one so that intents can drive it. */
sealed interface Screen {
    data object Home : Screen
    data object AllApps : Screen
    data object AddToHome : Screen
    data class Settings(val section: SettingsSection) : Screen
}

enum class SettingsSection { HOME, BACKGROUND, ICONS, SCREENSAVER, ABOUT }

/** An extra for the launcher's activity: a [SettingsSection] name. The settings open on that section. */
const val EXTRA_SETTINGS_SECTION = "io.github.andrianleah.lanternfish.SETTINGS_SECTION"

/** Where focus lands when the home appears. */
sealed interface HomeFocus {
    /** The first card, or the Add card when the home is empty. */
    data object First : HomeFocus
    data class Card(val packageName: String) : HomeFocus
    data object AddCard : HomeFocus
    data object AllAppsButton : HomeFocus
    data object SettingsButton : HomeFocus
}
