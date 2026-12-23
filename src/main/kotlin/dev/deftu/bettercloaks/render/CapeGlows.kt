package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.api.CapeGlow
import dev.deftu.bettercloaks.source.TextureId
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
//?} else {
/*import net.minecraft.client.renderer.RenderType
*///?}

/** The glow layers other mods draw on capes. The first one that has something for a cape wins. */
object CapeGlows {
    const val FULL_BRIGHT = 0xF000F0
    private val glows = ArrayList<CapeGlow>()

    fun register(glow: CapeGlow) {
        glows += glow
    }

    fun of(cape: TextureId): RenderType? {
        for (i in glows.indices) glows[i].renderType(cape)?.let { return it }
        return null
    }
}
//?}
