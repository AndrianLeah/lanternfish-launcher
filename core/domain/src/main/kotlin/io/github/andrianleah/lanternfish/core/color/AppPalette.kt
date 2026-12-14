package io.github.andrianleah.lanternfish.core.color

data class AppPalette(
    val brand: Argb,
    val container: Argb,
    val shape: Argb,
    val onShape: Argb,
    val text: Argb,
) {
    companion object {
        fun from(brand: Argb) = AppPalette(
            brand = brand,
            container = brand.mixInto(ColorTokens.SurfaceContainer, 0.16f),
            shape = brand.lighten(0.25f),
            onShape = brand.darken(0.82f),
            text = brand.lighten(0.88f),
        )
    }
}
