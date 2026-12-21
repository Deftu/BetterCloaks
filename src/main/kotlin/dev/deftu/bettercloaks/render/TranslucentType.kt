package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.source.TextureId
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
//?} else {
/*import net.minecraft.client.renderer.RenderType
*///?}

/** Remembers the last render type, as vanilla allocates a cache key on every lookup. */
class TranslucentType {
    private var texture: TextureId? = null
    private var type: RenderType? = null

    fun of(texture: TextureId): RenderType {
        val cached = type
        if (cached != null && texture == this.texture) return cached
        //? if >=1.21.11 {
        val created = RenderTypes.entityTranslucent(texture)
        //?} else {
        /*val created = RenderType.entityTranslucent(texture)
        *///?}
        this.texture = texture
        type = created
        return created
    }
}
//?}
