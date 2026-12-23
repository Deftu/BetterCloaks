package dev.deftu.bettercloaks.render

//? if >=1.21 <1.21.11 {
/*import dev.deftu.bettercloaks.core.elytra.WingInputs
import net.minecraft.client.Minecraft
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.util.Mth
import net.minecraft.world.entity.LivingEntity

object ImmediateWings {
    private val inputs = WingInputs()

    // leftWing is as vanilla has just posed it.
    @JvmStatic
    fun step(entity: LivingEntity, leftWing: ModelPart, walkSpeed: Float): PlayerWings? {
        if (entity !is AbstractClientPlayer || !WingSimulation.active) return null

        val client = Minecraft.getInstance()
        val partialTick = client.timer.getGameTimeDeltaPartialTick(true)
        val t = partialTick.toDouble()
        inputs.x = Mth.lerp(t, entity.xo, entity.x)
        inputs.y = Mth.lerp(t, entity.yo, entity.y)
        inputs.z = Mth.lerp(t, entity.zo, entity.z)
        inputs.bodyYaw = ImmediateCapeRenderer.bodyYaw(entity, partialTick)
        inputs.age = entity.tickCount
        inputs.pitch = leftWing.xRot
        inputs.yaw = leftWing.yRot
        inputs.roll = leftWing.zRot
        inputs.walkSpeed = walkSpeed
        inputs.glide = if (entity.isFallFlying) ImmediateCapeRenderer.flyScale(entity, partialTick) else 0f
        inputs.swim = entity.getSwimAmount(partialTick)
        inputs.gliding = entity.isFallFlying
        inputs.onGround = entity.onGround()
        inputs.crouching = entity.isCrouching
        inputs.riding = entity.isPassenger
        return WingSimulation.step(entity.uuid, inputs, entity.distanceToSqr(client.gameRenderer.mainCamera.position))
    }
}
*///?}
