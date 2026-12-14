package io.github.andrianleah.lanternfish.core.color

data class BackgroundTint(val c1: Argb, val c2: Argb, val c3: Argb) {
    companion object {
        fun from(brand: Argb): BackgroundTint {
            val (h, s, l) = brand.toHsl().let { Triple(it[0], it[1], it[2]) }
            return BackgroundTint(brand, Argb.fromHsl(h - 30f, s, l), Argb.fromHsl(h + 25f, s, l))
        }

        val Default = from(Argb.parse("#7B5CFF"))
    }
}
