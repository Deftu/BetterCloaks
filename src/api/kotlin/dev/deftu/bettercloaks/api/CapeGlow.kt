package dev.deftu.bettercloaks.api

//? if >=1.21 {
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier as TextureId
//?} else {
/*import net.minecraft.client.renderer.RenderType
import net.minecraft.resources.ResourceLocation as TextureId
*///?}

/** A full-bright layer over a cape. */
public fun interface CapeGlow {
    /** What to draw over the cape with this texture, or null for nothing. Called for every cape on every frame, so don't create a new one each time. */
    public fun renderType(cape: TextureId): RenderType?
}
//?}
