package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.ui.graphics.ImageBitmap
import dev.deftu.bettercloaks.core.banner.BannerPattern

/**
 * The patterns a [PatternPicker] offers and where their icons come from. [icon] is read in
 * composition; [request] asks for one it doesn't have yet.
 */
class PatternChoices(
    offered: (BannerPattern) -> Boolean,
    val icon: (BannerPattern) -> ImageBitmap?,
    val request: (BannerPattern) -> Unit,
) {
    val vanilla: List<BannerPattern> = BannerPattern.entries.filter { !it.optifineOnly && offered(it) }
    val optifineOnly: List<BannerPattern> = BannerPattern.entries.filter { it.optifineOnly && offered(it) }
}
