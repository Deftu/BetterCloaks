package dev.deftu.bettercloaks.render

//? if <1.21 {
/*import com.mojang.blaze3d.platform.GlStateManager

// 1.8.9 doesn't sort translucent quads, so the side facing away goes first. Leaves culling off, as entities draw.
object LegacyTranslucentCape {
    private const val GL_FRONT = 1028
    private const val GL_BACK = 1029

    fun draw(geometry: CapeGeometry) {
        GlStateManager.enableCull()
        GlStateManager.cullFace(GL_FRONT)
        CapeVertexWriter.draw(geometry)
        GlStateManager.cullFace(GL_BACK)
        CapeVertexWriter.draw(geometry)
        GlStateManager.disableCull()
    }
}
*///?}
