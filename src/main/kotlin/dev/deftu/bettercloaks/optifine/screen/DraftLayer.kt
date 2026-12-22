package dev.deftu.bettercloaks.optifine.screen

import dev.deftu.bettercloaks.core.banner.BannerLayer

/** A banner layer in the editor. [id] stays the same while the layer is moved or changed. */
data class DraftLayer(val id: Int, val layer: BannerLayer)
