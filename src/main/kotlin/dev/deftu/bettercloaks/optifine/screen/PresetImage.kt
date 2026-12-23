package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.ui.graphics.ImageBitmap
import dev.deftu.bettercloaks.core.editor.CapeFace
import dev.deftu.bettercloaks.core.editor.CapeLayout
import dev.deftu.bettercloaks.core.optifine.CapePreset
import dev.deftu.bettercloaks.core.source.CapeImage
import dev.deftu.bettercloaks.core.source.CapeImages
import dev.deftu.bettercloaks.editor.CapeBitmap
import dev.deftu.bettercloaks.optifine.OptiFineEditor
import org.polyfrost.compose.backend.asComposeImageBitmap

/** One of OptiFine's own designs: the whole texture, and its front for the picker. */
class PresetImage private constructor(val cape: CapeImage, val front: ImageBitmap) {
    companion object {
        val loader = ImageLoader(::load)

        private fun load(preset: CapePreset): PresetImage? {
            val cape = OptiFineEditor.site.presetPreview(preset)?.let { CapeImages.decode(it) } ?: return null
            val rect = CapeLayout(cape.width).rect(CapeFace.FRONT)
            val front = CapeBitmap(1).apply { fill(cape.frames[0], cape.width, rect.x, rect.y, rect.width, rect.height) }.bitmap ?: return null
            return PresetImage(cape, front.asComposeImageBitmap())
        }
    }
}
