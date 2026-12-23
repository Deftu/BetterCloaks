package dev.deftu.bettercloaks.editor

import com.mojang.blaze3d.pipeline.RenderTarget
import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.config.EffectMode
import dev.deftu.bettercloaks.core.physics.Cloth
import dev.deftu.bettercloaks.editor.view.ViewProjection
import dev.deftu.bettercloaks.render.CapeGeometry

/**
 * Draws the previewed player with the game's own renderer: vanilla's model, skin, lighting and
 * elytra, and Better Cloaks' cape renderer fed the scene's cloth and the source's texture. Built by hand, so it
 * needs no world. The scene's limb poses always match what was drawn, so hits land on it.
 */
class PreviewRenderer(private val scene: PreviewScene, private val source: PreviewSource) : AutoCloseable {
    private val view = ViewProjection()
    private val cape = PreviewTexture(CAPE_PATH)
    //? if >=1.21.11 {
    private val player = AvatarPreview(scene)
    //?} else {
    /*private val player = ModelPreview(scene, source)
    *///?}
    private var geometry: CapeGeometry? = null

    /** For `McContent`: draws one frame into [RenderTarget], false when there is nothing to show yet. */
    val render: (RenderTarget, Int, Int) -> Boolean = ::render

    private fun render(target: RenderTarget, width: Int, height: Int): Boolean {
        val frame = source.shown ?: return false
        val frameWidth = scene.frameWidth
        if (frameWidth <= 0) return false
        scene.step()
        val cloth = scene.cloth ?: return false
        cape.update(frame, frameWidth, frame.size / frameWidth, source.shownVersion)
        scene.camera(view, width.toFloat(), height.toFloat())
        return player.draw(target, width, height, view, geometry(cloth), cape.id)
    }

    private fun geometry(cloth: Cloth): CapeGeometry {
        val current = geometry ?: CapeGeometry(cloth, scene.style).also {
            it.light = FULL_BRIGHT
            it.translucent = true
            geometry = it
        }

        current.cloth = cloth
        current.style = scene.style
        current.glint = BetterCloaksConfig.settings.glintYou == EffectMode.ALWAYS
        return current
    }

    override fun close() {
        player.close()
        cape.close()
    }

    private companion object {
        const val FULL_BRIGHT = 0xF000F0
        const val CAPE_PATH = "editor/preview"
    }
}
