package dev.deftu.bettercloaks.optifine.screen

import dev.deftu.bettercloaks.core.banner.BannerCodec
import dev.deftu.bettercloaks.core.banner.BannerVAlign
import dev.deftu.bettercloaks.core.optifine.CapePreset

/** Everything the user has set in the editor. Each mode keeps its own values while another is picked. */
data class CapeDraft(val mode: EditorMode, val preset: CapePreset, val custom: CustomColours, val banner: BannerDraft) {
    /** Null when there is nothing OptiFine can render: a banner code the codec rejects. */
    fun previewKey(): PreviewKey? = when (mode) {
        EditorMode.PRESET -> PreviewKey.Preset(preset)
        EditorMode.CUSTOM -> PreviewKey.Cape(custom)
        EditorMode.BANNER -> bannerCode()?.let { PreviewKey.Banner(it, banner.top, banner.bottom, banner.valign) }
    }

    /** The code to put on the clipboard for OptiFine's page; null outside banner mode. */
    fun codeToCopy(): String? = if (mode == EditorMode.BANNER) bannerCode() else null

    /**
     * What to set on OptiFine's page to get this cape, in the page's order. Empty when the banner
     * code is one the page would reject. The page is English only, so its labels aren't translated.
     */
    fun siteFields(): List<SiteField> = when (mode) {
        EditorMode.PRESET -> listOf(SiteField(DESIGN, label(preset.id), false))
        EditorMode.CUSTOM -> listOf(
            SiteField(DESIGN, "Custom...", false),
            SiteField("Top", custom.top, true),
            SiteField("Text", custom.text, true),
            SiteField("Bottom", custom.bottom, true),
            SiteField("Shadow", custom.shadow, true),
        )
        EditorMode.BANNER -> bannerCode()?.let {
            listOf(
                SiteField(DESIGN, "Banner...", false),
                SiteField("URL", it, true),
                SiteField("Top", banner.top, true),
                SiteField("Align", label(banner.valign.name), false),
                SiteField("Bottom", banner.bottom, true),
            )
        }.orEmpty()
    }

    private fun bannerCode(): String? = banner.code.takeIf { BannerCodec.check(it) == null }

    private fun label(name: String) = name.lowercase().replaceFirstChar { it.uppercaseChar() }

    companion object {
        private const val DESIGN = "Design"
        private const val WHITE = "FFFFFF"

        /** The colours are the ones OptiFine's own page starts with. */
        val DEFAULT = CapeDraft(
            EditorMode.BANNER,
            CapePreset.STANDARD,
            CustomColours("882D2D", "E29F00", "5C1C1C", "441616"),
            BannerDraft.of("", WHITE, WHITE, BannerVAlign.SCALE),
        )
    }
}
