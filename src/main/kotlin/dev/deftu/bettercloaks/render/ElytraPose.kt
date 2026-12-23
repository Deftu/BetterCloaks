package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.core.elytra.ElytraFit
import net.minecraft.client.model.geom.ModelPart
//? if >=1.21.11 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState
//?} else {
/*import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.world.entity.LivingEntity
*///?}

object ElytraPose {
    /**
     * Reseats wings that vanilla has just posed. Opened wings keep vanilla's place, and so do [crouching] ones:
     * the back leans before they open, and would swallow wings this close.
     */
    @JvmStatic
    fun fit(left: ModelPart, right: ModelPart, crouching: Boolean) {
        val amount = if (BetterCloaksConfig.settings.fitElytra && !crouching) ElytraFit.folded(left.zRot) else 0f
        // 1.21.1 never puts x and z back itself, so they're set even when there's nothing to change.
        left.x = left.initialPose.x + amount * ElytraFit.SPREAD
        left.y += amount * ElytraFit.DROP
        left.z = left.initialPose.z - amount * ElytraFit.PULL
        left.xRot -= amount * ElytraFit.TUCK
        right.x = right.initialPose.x - amount * ElytraFit.SPREAD
        right.y += amount * ElytraFit.DROP
        right.z = right.initialPose.z - amount * ElytraFit.PULL
        right.xRot -= amount * ElytraFit.TUCK
    }

    //? if >=1.21.11 {
    @JvmStatic
    fun lift(state: AvatarRenderState) {
        if (!BetterCloaksConfig.settings.liftElytra) return
        val lift = ElytraFit.lift(state.elytraRotZ, state.walkAnimationSpeed, state.fallFlyingScale(), state.swimAmount)
        state.elytraRotX += lift * ElytraFit.LIFT_TILT
        state.elytraRotY += lift * ElytraFit.LIFT_TURN
    }
    //?} else {
    /*private const val GLIDE_TICKS_SQ = 100f

    @JvmStatic
    fun lift(left: ModelPart, right: ModelPart, wearer: LivingEntity, walkSpeed: Float) {
        if (!BetterCloaksConfig.settings.liftElytra || wearer !is AbstractClientPlayer) return
        val gliding = wearer.fallFlyingTicks
        val glide = (gliding * gliding / GLIDE_TICKS_SQ).coerceAtMost(1f)
        val lift = ElytraFit.lift(left.zRot, walkSpeed, glide, wearer.getSwimAmount(1f))
        left.xRot += lift * ElytraFit.LIFT_TILT
        left.yRot += lift * ElytraFit.LIFT_TURN
        right.xRot += lift * ElytraFit.LIFT_TILT
        right.yRot -= lift * ElytraFit.LIFT_TURN
    }
    *///?}
}
//?}
