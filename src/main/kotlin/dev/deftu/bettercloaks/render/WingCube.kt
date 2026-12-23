package dev.deftu.bettercloaks.render

//? if >=1.21 {
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import dev.deftu.bettercloaks.core.elytra.WingLook
import dev.deftu.bettercloaks.core.elytra.WingSide
import dev.deftu.bettercloaks.core.elytra.mesh.WingMesher
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.core.Direction
import java.util.EnumSet

/** Takes the place of a wing's own cubes, so it goes through every render type vanilla and other mods draw the wings with. */
class WingCube(private val original: List<ModelPart.Cube>, box: ModelPart.Cube, private val side: WingSide) :
    ModelPart.Cube(
        TEX_U, 0,
        box.minX, box.minY, box.minZ,
        box.maxX - box.minX, box.maxY - box.minY, box.maxZ - box.minZ,
        GROW, GROW, GROW,
        side == WingSide.RIGHT, TEX_W, TEX_H, FACES,
    ) {
    /** The wings to draw next, or null for the original cubes. */
    var wings: PlayerWings? = null

    override fun compile(pose: PoseStack.Pose, buffer: VertexConsumer, light: Int, overlay: Int, colour: Int) {
        val wings = wings
        if (wings == null || wings.style.look == WingLook.VANILLA) {
            for (i in original.indices) original[i].compile(pose, buffer, light, overlay, colour)
            return
        }

        CapeVertexWriter.begin(pose, buffer, light, overlay, colour)
        MESHER.emit(side, wings.pose, wings.style, wings.fine, CapeVertexWriter)
        CapeVertexWriter.end()
    }

    private companion object {
        // Vanilla's wing box, for mods that read a cube's shape instead of drawing it.
        const val TEX_U = 22
        const val TEX_W = 64f
        const val TEX_H = 32f
        const val GROW = 1f
        val FACES: Set<Direction> = EnumSet.allOf(Direction::class.java)

        // Only used on the render thread.
        val MESHER = WingMesher()
    }
}
//?}
