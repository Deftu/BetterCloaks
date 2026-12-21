package dev.deftu.bettercloaks.render

//? if <1.21 {
/*import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.Minecraft
import net.minecraft.resources.ResourceLocation

// Mirrors the enchanted armour pass in 1.8.9's armour layer, then puts back the state the cape layer drew with.
object LegacyCapeGlint {
    private const val GL_SRC_COLOR = 768
    private const val GL_ONE = 1
    private const val GL_SRC_ALPHA = 770
    private const val GL_ONE_MINUS_SRC_ALPHA = 771
    private const val GL_EQUAL = 514
    private const val GL_LEQUAL = 515
    private const val GL_MODELVIEW = 5888
    private const val GL_TEXTURE = 5890

    private const val PASSES = 2
    private const val TINT = 0.76f
    private const val RED = 0.5f * TINT
    private const val GREEN = 0.25f * TINT
    private const val BLUE = 0.8f * TINT
    private const val SCALE = 1f / 3f
    private const val ANGLE = 30f
    private const val SPEED = 0.001f
    private const val SPEED_STEP = 0.003f
    private const val TICKS_PER_SECOND = 20f

    private val TEXTURE = ResourceLocation("textures/misc/enchanted_item_glint.png")

    fun draw(geometry: CapeGeometry, time: Float) {
        Minecraft.getInstance().textureManager.bind(TEXTURE)
        GlStateManager.enableBlend()
        GlStateManager.blendFunc(GL_SRC_COLOR, GL_ONE)
        GlStateManager.depthFunc(GL_EQUAL)
        GlStateManager.depthMask(false)
        GlStateManager.disableLighting()
        GlStateManager.color4f(RED, GREEN, BLUE, 1f)

        for (pass in 0 until PASSES) {
            GlStateManager.matrixMode(GL_TEXTURE)
            GlStateManager.loadIdentity()
            GlStateManager.scalef(SCALE, SCALE, SCALE)
            GlStateManager.rotatef(ANGLE - pass * 2 * ANGLE, 0f, 0f, 1f)
            GlStateManager.translatef(0f, time * (SPEED + pass * SPEED_STEP) * TICKS_PER_SECOND, 0f)
            GlStateManager.matrixMode(GL_MODELVIEW)
            CapeVertexWriter.draw(geometry)
        }

        GlStateManager.matrixMode(GL_TEXTURE)
        GlStateManager.loadIdentity()
        GlStateManager.matrixMode(GL_MODELVIEW)
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        GlStateManager.enableLighting()
        GlStateManager.depthMask(true)
        GlStateManager.depthFunc(GL_LEQUAL)
        GlStateManager.blendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        GlStateManager.disableBlend()
    }
}
*///?}
