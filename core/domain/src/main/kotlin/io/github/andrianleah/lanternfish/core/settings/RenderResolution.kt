package io.github.andrianleah.lanternfish.core.settings

/**
 * How many lines of the display the launcher draws, at most: [UHD] draws at a 4K display's own resolution, the
 * others draw less and let the display enlarge it, which is lighter. A display offers only the heights it reaches.
 */
enum class RenderResolution(val height: Int) { UHD(2160), QHD(1440), FHD(1080) }
