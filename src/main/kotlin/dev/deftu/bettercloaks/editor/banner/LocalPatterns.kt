package dev.deftu.bettercloaks.editor.banner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import dev.deftu.bettercloaks.core.banner.BannerCode
import dev.deftu.bettercloaks.core.banner.BannerColour
import dev.deftu.bettercloaks.core.banner.BannerLayer
import dev.deftu.bettercloaks.core.banner.BannerMask
import dev.deftu.bettercloaks.core.banner.BannerPattern
import dev.deftu.bettercloaks.core.banner.BannerRaster
import dev.deftu.bettercloaks.core.banner.BannerVAlign
import dev.deftu.bettercloaks.source.TextureId
import net.minecraft.client.Minecraft
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import java.io.IOException
import java.io.InputStream
import java.util.EnumMap
import javax.imageio.ImageIO
//? if >=1.21 {
import net.minecraft.server.packs.resources.ResourceManager
//?} else {
/*import net.minecraft.client.resource.manager.ResourceManager
*///?}

/**
 * Banner pattern masks read from the game's resources (resource packs included), and picker icons
 * drawn from them. Reading runs on its own thread; results land on the client thread.
 */
object LocalPatterns {
    private const val DIRECTORY = "textures/entity/banner/"
    private const val ICON_FILL = 0xFFFFFF

    private class Loaded(val masks: Map<BannerPattern, ByteArray>, val icons: Map<BannerPattern, ImageBitmap>)

    private var loaded by mutableStateOf<Loaded?>(null)
    private var reading = false

    /** Null until the first [refresh] finishes. */
    val masks: Map<BannerPattern, ByteArray>? get() = loaded?.masks

    fun icon(pattern: BannerPattern): ImageBitmap? = loaded?.icons?.get(pattern)

    /** Patterns this version has textures for, never OptiFine's own. */
    fun offered(pattern: BannerPattern): Boolean = !pattern.optifineOnly && masks?.containsKey(pattern) == true

    /** Reads the masks again, e.g. after a resource pack change. The last set stays in use meanwhile. Client thread only. */
    fun refresh() {
        if (reading) return
        reading = true
        val manager = Minecraft.getInstance().resourceManager
        Thread({
            // A resource reload racing this read can throw anything; the dialog then offers no patterns rather than spinning.
            val masks = runCatching { read(manager) }.getOrDefault(emptyMap())
            onClientThread {
                loaded = Loaded(masks, icons(masks))
                reading = false
            }
        }, "Better Cloaks banner patterns").apply { isDaemon = true }.start()
    }

    private fun read(manager: ResourceManager): Map<BannerPattern, ByteArray> {
        val masks = EnumMap<BannerPattern, ByteArray>(BannerPattern::class.java)
        for (pattern in BannerPattern.entries) {
            val name = pattern.texture ?: continue
            val image = try {
                open(manager, DIRECTORY + name + ".png")?.use(ImageIO::read)
            } catch (_: IOException) {
                null
            } ?: continue
            val argb = image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
            BannerMask.extract(argb, image.width, image.height, LEGACY_MASKS)?.let { masks[pattern] = it }
        }

        return masks
    }

    // One black layer on a white banner, cropped to the cape front, like the icons OptiFine renders.
    private fun icons(masks: Map<BannerPattern, ByteArray>): Map<BannerPattern, ImageBitmap> {
        val flag = IntArray(BannerMask.SIZE)
        val cape = IntArray(BannerRaster.WIDTH * BannerRaster.HEIGHT)
        val icons = EnumMap<BannerPattern, ImageBitmap>(BannerPattern::class.java)
        for (pattern in masks.keys) {
            if (pattern.optifineOnly) continue
            BannerRaster.drawFlag(BannerCode(BannerColour.WHITE, listOf(BannerLayer(BannerColour.BLACK, pattern))), masks::get, flag)
            BannerRaster.drawCape(flag, BannerVAlign.SCALE, ICON_FILL, ICON_FILL, cape)
            val bytes = ByteArray(BannerRaster.FRONT_WIDTH * BannerRaster.FRONT_HEIGHT * 4)
            var o = 0
            for (y in 0 until BannerRaster.FRONT_HEIGHT) {
                for (x in 0 until BannerRaster.FRONT_WIDTH) {
                    val c = cape[(BannerRaster.FRONT_Y + y) * BannerRaster.WIDTH + BannerRaster.FRONT_X + x]
                    bytes[o] = (c shr 16).toByte()
                    bytes[o + 1] = (c shr 8).toByte()
                    bytes[o + 2] = c.toByte()
                    bytes[o + 3] = (c ushr 24).toByte()
                    o += 4
                }
            }
            icons[pattern] = PolyBitmap(BannerRaster.FRONT_WIDTH, BannerRaster.FRONT_HEIGHT, bytes).asComposeImageBitmap()
        }

        return icons
    }

    private fun open(manager: ResourceManager, path: String): InputStream? {
        //? if >=1.21 {
        return manager.getResource(TextureId.withDefaultNamespace(path)).orElse(null)?.open()
        //?} else {
        /*return manager.getResource(TextureId(path)).asStream()
        *///?}
    }

    private fun onClientThread(task: Runnable) {
        //? if >=1.21 {
        Minecraft.getInstance().execute(task)
        //?} else {
        /*Minecraft.getInstance().submit(task)
        *///?}
    }

    //? if >=1.21 {
    private const val LEGACY_MASKS = false
    //?} else {
    /*private const val LEGACY_MASKS = true
    *///?}
}
