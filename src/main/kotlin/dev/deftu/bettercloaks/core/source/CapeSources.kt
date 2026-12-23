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

    /** The sources that can be used right now. A saved order can still name others. */
    fun available(localCapes: Boolean = LocalSource.enabled): List<String> =
        if (localCapes) LABELS.asList() else LABELS.filter { it != LocalSource.label }

    /** Puts what [saved] has besides the [available] sources back into a changed order, as close to its old place as it gets. */
    fun merge(changed: List<String>, saved: List<String>, available: List<String> = available()): List<String> {
        val merged = changed.toMutableList()
        saved.forEachIndexed { index, label -> if (label !in available && label !in merged) merged.add(minOf(index, merged.size), label) }
        return merged
    }

    /** Turns the labels picked in config, in order, into indices into [ALL] and [MOJANG]. */
    fun order(labels: Array<String>, available: List<String> = available()): IntArray {
        val order = labels.filter { it in available }.mapNotNull { label ->
            if (label == MOJANG_LABEL) MOJANG else ALL.indexOfFirst { it.label == label }.takeIf { it >= 0 }
        }.distinct().toIntArray()

        return if (order.contentEquals(VANILLA_ONLY)) VANILLA_ONLY else order
    }
}
