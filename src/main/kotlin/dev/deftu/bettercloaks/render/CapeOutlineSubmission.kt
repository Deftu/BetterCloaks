package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.SubmitNodeCollector

/** The cape in one flat colour, for the glowing outline. */
class CapeOutlineSubmission(private val geometry: CapeGeometry) : SubmitNodeCollector.CustomGeometryRenderer {
    var colour = 0

    override fun render(pose: PoseStack.Pose, buffer: VertexConsumer) = CapeVertexWriter.draw(geometry, pose, buffer, colour)
}
//?}
