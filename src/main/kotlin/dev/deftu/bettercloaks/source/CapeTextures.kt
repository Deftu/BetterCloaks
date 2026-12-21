package dev.deftu.bettercloaks.source

import dev.deftu.bettercloaks.BetterCloaks
import net.minecraft.client.Minecraft
//? if >=1.21 {
import com.mojang.blaze3d.platform.NativeImage
//?} else {
/*import java.awt.image.BufferedImage
*///?}
//? if >=26.4 {
import net.minecraft.client.renderer.texture.ExternalTextureProvider
import net.minecraft.client.renderer.texture.TextureResources
//?} else {
/*import net.minecraft.client.renderer.texture.DynamicTexture
*///?}

object CapeTextures {
    //? if >=26.4 {
    private val resources = HashMap<TextureId, TextureResources>()
    //?}

    fun upload(path: String, width: Int, height: Int, argb: IntArray): TextureId {
        //? if >=1.21 {
        val id = TextureId.fromNamespaceAndPath(BetterCloaks.ID, path)
        //?} else {
        /*val id = TextureId(BetterCloaks.ID, path)
        *///?}
        val textures = Minecraft.getInstance().textureManager

        //? if >=1.21 {
        val image = NativeImage(width, height, false)
        for (y in 0 until height) {
            for (x in 0 until width) {
                //? if >=1.21.11 {
                image.setPixel(x, y, argb[y * width + x])
                //?} else {
                /*image.setPixelRGBA(x, y, toAbgr(argb[y * width + x]))
                *///?}
            }
        }
        //?} else {
        /*val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, width, height, argb, 0, width)
        *///?}

        //? if >=26.4 {
        val texture = image.use { TextureResources.from2dImage({ id.toString() }, it) }
        resources[id] = texture
        textures.registerProvider(id, ExternalTextureProvider(texture))
        //?} else if >=1.21.11 {
        /*textures.register(id, DynamicTexture({ id.toString() }, image))
        *///?} else {
        /*textures.register(id, DynamicTexture(image))
        *///?}
        return id
    }

    fun release(id: TextureId) {
        val textures = Minecraft.getInstance().textureManager
        textures.release(id)
        //? if >=26.4 {
        resources.remove(id)?.close()
        //?} else if <1.21 {
        /*// Releasing frees the GL texture but leaves the entry in the map.
        textures.textures.remove(id)
        *///?}
    }

    //? if >=1.21 <1.21.11 {
    /*// NativeImage stores ABGR here.
    private fun toAbgr(argb: Int): Int = (argb and 0xFF00FF00.toInt()) or (argb shr 16 and 0xFF) or (argb and 0xFF shl 16)
    *///?}
}
