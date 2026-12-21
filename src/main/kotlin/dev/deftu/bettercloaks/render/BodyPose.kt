package dev.deftu.bettercloaks.render

//? if >=1.21 {
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.model.geom.ModelPart
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.render.model.ModelPart
*///?}

object BodyPose {
    // Newer vanilla's cape offset over a chestplate, in blocks. Applied in body space so it follows the crouch lean.
    private const val CHESTPLATE_LIFT = -0.053125f
    private const val CHESTPLATE_PUSH = 0.06875f

    //? if >=1.21 {
    private const val PX_PER_BLOCK = 16f

    fun apply(poseStack: PoseStack, body: ModelPart, chestplate: Boolean) {
        poseStack.translate(body.x / PX_PER_BLOCK, body.y / PX_PER_BLOCK, body.z / PX_PER_BLOCK)
        if (body.xRot != 0f || body.yRot != 0f || body.zRot != 0f) {
            val last = poseStack.last()
            last.pose().rotateZYX(body.zRot, body.yRot, body.xRot)
            last.normal().rotateZYX(body.zRot, body.yRot, body.xRot)
        }

        if (chestplate) poseStack.translate(0f, CHESTPLATE_LIFT, CHESTPLATE_PUSH)
    }
    //?} else {
    /*private const val MODEL_SCALE = 0.0625f

    // HumanoidModel.render lowers a sneaking model by this much inside its own matrix push. Layers
    // never get it, which is why the vanilla cape floats off a crouching player.
    private const val SNEAK_DROP = 0.2f

    fun apply(body: ModelPart, sneaking: Boolean, chestplate: Boolean) {
        if (sneaking) GlStateManager.translatef(0f, SNEAK_DROP, 0f)
        body.transform(MODEL_SCALE)
        if (chestplate) GlStateManager.translatef(0f, CHESTPLATE_LIFT, CHESTPLATE_PUSH)
    }
    *///?}
}
