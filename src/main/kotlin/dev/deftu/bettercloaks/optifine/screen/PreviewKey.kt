package dev.deftu.bettercloaks.optifine.screen

import dev.deftu.bettercloaks.core.banner.BannerVAlign
import dev.deftu.bettercloaks.core.optifine.CapePreset

/** What a preview render shows. Two equal keys give the same image. */
sealed interface PreviewKey {
    data class Preset(val preset: CapePreset) : PreviewKey

    data class Cape(val colours: CustomColours) : PreviewKey

    data class Banner(val code: String, val top: String, val bottom: String, val valign: BannerVAlign) : PreviewKey

    /** Layer edits come in bursts (dragging, typing a code), so they wait; colour and align changes fetch at once. */
    fun waitsAfter(previous: PreviewKey?): Boolean = this is Banner && previous is Banner && code != previous.code
}
