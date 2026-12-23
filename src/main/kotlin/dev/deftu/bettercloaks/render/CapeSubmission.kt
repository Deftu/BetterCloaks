package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.SubmitNodeCollector

class CapeSubmission(val geometry: CapeGeometry) : SubmitNodeCollector.CustomGeometryRenderer {
    val outline = CapeOutlineSubmission(geometry)
    val glow = CapeGlowSubmission(geometry)

    override fun render(pose: PoseStack.Pose, buffer: VertexConsumer) = CapeVertexWriter.draw(geometry, pose, buffer)
}
//?}
