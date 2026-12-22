package dev.deftu.bettercloaks.core.source

object CapeSources {
    /** Stands for the vanilla cape in a source order. */
    const val MOJANG = -1
    const val MOJANG_LABEL = "Mojang"

    // Indices into ALL.
    const val LOCAL = 0

    const val OPTIFINE = 1

    val ALL: List<CapeSource> = listOf(LocalSource, OptiFineSource, MinecraftCapesSource, CosmeticaSource, LabyModSource)
    val LABELS: Array<String> = arrayOf(MOJANG_LABEL) + ALL.map { it.label }

    val VANILLA_ONLY = intArrayOf(MOJANG)

    /** Turns the labels picked in config, in order, into indices into [ALL] and [MOJANG]. */
    fun order(labels: Array<String>): IntArray {
        val order = labels.mapNotNull { label ->
            if (label == MOJANG_LABEL) MOJANG else ALL.indexOfFirst { it.label == label }.takeIf { it >= 0 }
        }.distinct().toIntArray()

        return if (order.contentEquals(VANILLA_ONLY)) VANILLA_ONLY else order
    }
}
