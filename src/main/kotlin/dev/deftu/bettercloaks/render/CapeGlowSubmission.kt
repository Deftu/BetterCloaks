package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.SubmitNodeCollector

/** The cape again at full brightness, for a glow layer. */
class CapeGlowSubmission(private val geometry: CapeGeometry) : SubmitNodeCollector.CustomGeometryRenderer {
    override fun render(pose: PoseStack.Pose, buffer: VertexConsumer) = CapeVertexWriter.draw(geometry, pose, buffer, light = CapeGlows.FULL_BRIGHT)
}
//?}
