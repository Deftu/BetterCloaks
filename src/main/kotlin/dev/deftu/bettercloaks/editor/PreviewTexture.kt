package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.BetterCloaks
import dev.deftu.bettercloaks.source.TextureId
import net.minecraft.client.Minecraft
//? if >=1.21 {
import com.mojang.blaze3d.platform.NativeImage
//?}
//? if >=26.4 {
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.renderer.texture.ExternalTextureProvider
import net.minecraft.client.renderer.texture.TextureResources
//?} else {
/*import net.minecraft.client.renderer.texture.DynamicTexture
*///?}
//? if >=1.21.11 {
import java.util.function.Supplier
//?}

/**
 * A texture the editor's 3D view draws with, nearest-sampled, under [id]. Only uploads when the
 * pixels or their version change; a new GPU texture only when the size does.
 */
class PreviewTexture(path: String) : AutoCloseable {
    //? if >=1.21 {
    val id: TextureId = TextureId.fromNamespaceAndPath(BetterCloaks.ID, path)
    //?} else {
    /*val id = TextureId(BetterCloaks.ID, path)
    *///?}

    //? if >=26.4 {
    private var resources: TextureResources? = null
    //?} else {
    /*private var texture: DynamicTexture? = null
    *///?}
    //? if >=1.21 {
    private var image: NativeImage? = null
    //?}
    private var width = 0
    private var height = 0
    private var version = -1
    private var source: IntArray? = null

    /** Shows [argb], row-major and [width] × [height]; [version] moves whenever its pixels may have changed. */
    fun update(argb: IntArray, width: Int, height: Int, version: Int) {
        val sized = width == this.width && height == this.height
        if (version == this.version && argb === source && sized) return
        this.version = version
        source = argb
        if (!sized) {
            release()
            this.width = width
            this.height = height
            create()
        }

        write(argb)
        upload()
    }

    private fun create() {
        //? if >=26.4 {
        image = NativeImage(width, height, false)
        //?} else {
        /*//? if >=1.21.11 {
        val created = DynamicTexture(LABEL, width, height, false)
        //?} else if >=1.21 {
        /^val created = DynamicTexture(width, height, false)
        ^///?} else {
        /^val created = DynamicTexture(width, height)
        ^///?}
        texture = created
        //? if >=1.21 {
        image = created.pixels
        //?}
        Minecraft.getInstance().textureManager.register(id, created)
        *///?}
    }

    private fun write(argb: IntArray) {
        //? if >=1.21 {
        val target = image ?: return
        for (y in 0 until height) {
            for (x in 0 until width) {
                //? if >=1.21.11 {
                target.setPixel(x, y, argb[y * width + x])
                //?} else {
                /*target.setPixelRGBA(x, y, toAbgr(argb[y * width + x]))
                *///?}
            }
        }
        //?} else {
        /*val target = texture?.pixels ?: return
        argb.copyInto(target, 0, 0, width * height)
        *///?}
    }

    private fun upload() {
        //? if >=26.4 {
        val target = image ?: return
        val current = resources
        if (current != null) {
            target.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), current.texture())
            return
        }

        val created = TextureResources.from2dImage(LABEL, target)
        resources = created
        Minecraft.getInstance().textureManager.registerProvider(id, ExternalTextureProvider(created))
        //?} else {
        /*texture?.upload()
        *///?}
    }

    override fun close() {
        release()
        width = 0
        height = 0
        version = -1
        source = null
    }

    private fun release() {
        val textures = Minecraft.getInstance().textureManager
        //? if >=26.4 {
        if (resources != null) textures.release(id)
        resources?.close()
        resources = null
        image?.close()
        //?} else {
        /*if (texture != null) textures.release(id)
        //? if <1.21 {
        /^// Releasing frees the GL texture but leaves the entry in the map.
        textures.textures.remove(id)
        ^///?}
        texture = null
        *///?}
        //? if >=1.21 {
        image = null
        //?}
    }

    //? if >=1.21.11 {
    private companion object {
        val LABEL = Supplier { "Better Cloaks editor preview" }
    }
    //?} else if >=1.21 {
    /*// NativeImage stores ABGR here.
    private fun toAbgr(argb: Int): Int = (argb and 0xFF00FF00.toInt()) or (argb shr 16 and 0xFF) or (argb and 0xFF shl 16)
    *///?}
}
