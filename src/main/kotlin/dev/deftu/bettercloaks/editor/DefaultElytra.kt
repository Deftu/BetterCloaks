package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.core.source.CapeImage
//? if >=1.21 {
import dev.deftu.bettercloaks.core.source.ImagePixels
import dev.deftu.bettercloaks.source.CapeSkins
import net.minecraft.client.Minecraft
import javax.imageio.ImageIO
//?}

/** The elytra texture a cape without its own elytra shows, resource packs included. */
object DefaultElytra {
    /** Null when it can't be read or isn't laid out like vanilla's. 1.8.9 has none. Blocks: call it off the render thread. */
    fun load(): CapeImage? {
        //? if >=1.21 {
        // A resource reload racing this read can throw anything; the elytra then starts out empty.
        return runCatching {
            val image = Minecraft.getInstance().resourceManager.open(CapeSkins.DEFAULT_ELYTRA).use(ImageIO::read)
            CapeImage(image.width, image.height, listOf(ImagePixels.argb(image))).takeIf { it.width >= CapeImage.BASE_WIDTH && it.width % CapeImage.BASE_WIDTH == 0 && it.height * 2 == it.width }
        }.getOrNull()
        //?} else {
        /*return null
        *///?}
    }
}
