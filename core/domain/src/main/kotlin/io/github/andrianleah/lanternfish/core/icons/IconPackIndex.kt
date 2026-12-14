package io.github.andrianleah.lanternfish.core.icons

class IconPackIndex(
    private val byComponent: Map<String, String>,
    private val byPackage: Map<String, String>,
) {
    fun drawableFor(pkg: String, activity: String): String? =
        byComponent["$pkg/$activity"] ?: byPackage[pkg]

    companion object {
        private const val PREFIX = "ComponentInfo{"

        /**
         * Reads appfilter.xml items, (component, drawable). `ComponentInfo{pkg/}`, with no activity, is the package's
         * own entry; otherwise the package takes its first activity's icon.
         */
        fun fromItems(items: Sequence<Pair<String, String>>): IconPackIndex {
            val byComponent = HashMap<String, String>()
            val byPackage = HashMap<String, String>()
            val packageEntries = HashMap<String, String>()
            for ((component, drawable) in items) {
                if (drawable.isBlank()) continue
                val attr = component.trim()
                if (!attr.startsWith(PREFIX) || !attr.endsWith("}")) continue
                val inner = attr.substring(PREFIX.length, attr.length - 1)
                val slash = inner.indexOf('/')
                if (slash < 0) continue
                val pkg = inner.substring(0, slash)
                val cls = inner.substring(slash + 1)
                if (pkg.isEmpty()) continue
                if (cls.isEmpty()) {
                    packageEntries.putIfAbsent(pkg, drawable)
                    continue
                }
                val fullClass = if (cls.startsWith(".")) pkg + cls else cls
                byComponent.putIfAbsent("$pkg/$fullClass", drawable)
                byPackage.putIfAbsent(pkg, drawable)
            }
            return IconPackIndex(byComponent, byPackage + packageEntries)
        }
    }
}
