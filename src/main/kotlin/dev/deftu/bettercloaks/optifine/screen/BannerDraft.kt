package dev.deftu.bettercloaks.optifine.screen

import dev.deftu.bettercloaks.core.banner.BannerCode
import dev.deftu.bettercloaks.core.banner.BannerCodec
import dev.deftu.bettercloaks.core.banner.BannerColour
import dev.deftu.bettercloaks.core.banner.BannerLayer
import dev.deftu.bettercloaks.core.banner.BannerPattern
import dev.deftu.bettercloaks.core.banner.BannerVAlign

/** A banner cape being edited. A null [base] is the transparent base; [top] and [bottom] are [HexColour] digits. */
data class BannerDraft(
    val base: BannerColour?,
    val layers: List<DraftLayer>,
    val top: String,
    val bottom: String,
    val valign: BannerVAlign,
    private val nextId: Int = layers.size,
) {
    val code: String get() = BannerCodec.encode(BannerCode(base, layers.map { it.layer }))

    val canAddLayer: Boolean get() = layers.size < BannerCode.MAX_LAYERS

    fun withLayerAdded(layer: BannerLayer = NEW_LAYER): BannerDraft {
        if (!canAddLayer) return this
        return copy(layers = layers + DraftLayer(nextId, layer), nextId = nextId + 1)
    }

    fun withLayerRemoved(id: Int): BannerDraft = copy(layers = layers.filterNot { it.id == id })

    fun withLayer(id: Int, layer: BannerLayer): BannerDraft =
        copy(layers = layers.map { if (it.id == id) it.copy(layer = layer) else it })

    /** Null when either index is out of range. */
    fun withLayerMoved(from: Int, to: Int): BannerDraft? {
        if (from !in layers.indices || to !in layers.indices) return null
        if (from == to) return this
        val moved = layers.toMutableList()
        moved.add(to, moved.removeAt(from))
        return copy(layers = moved)
    }

    /** Replaces the base and every layer, keeping the fill colours and alignment. */
    fun withBanner(banner: BannerCode): BannerDraft {
        val fresh = banner.layers.mapIndexed { i, layer -> DraftLayer(nextId + i, layer) }
        return copy(base = banner.base, layers = fresh, nextId = nextId + fresh.size)
    }

    companion object {
        private val NEW_LAYER = BannerLayer(BannerColour.BLACK, BannerPattern.BORDURE)
        private val DEFAULT_BASE = BannerColour.WHITE

        /** A draft of [code], or of a plain white banner when [code] isn't a clean code. */
        fun of(code: String, top: String, bottom: String, valign: BannerVAlign): BannerDraft {
            val banner = BannerCodec.decode(code) ?: BannerCode(DEFAULT_BASE, emptyList())
            val layers = banner.layers.mapIndexed { i, layer -> DraftLayer(i, layer) }
            return BannerDraft(banner.base, layers, top, bottom, valign)
        }
    }
}
