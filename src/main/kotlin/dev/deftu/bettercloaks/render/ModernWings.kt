package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import dev.deftu.bettercloaks.core.elytra.WingInputs
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.Avatar
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.equipment.EquipmentAssets
import java.util.UUID

object ModernWings {
    private val inputs = WingInputs()

    @JvmStatic
    fun extract(entity: Avatar, state: AvatarRenderState) = dress(state, entity.uuid, entity.tickCount, entity.onGround())

    /** Gives the player drawn from [state] moving wings, if they wear any. */
    fun dress(state: AvatarRenderState, uuid: UUID, age: Int = 0, onGround: Boolean = true) {
        state.`bettercloaks$setWings`(if (WingSimulation.active && showsWings(state)) step(state, uuid, age, onGround) else null)
    }

    private fun step(state: AvatarRenderState, uuid: UUID, age: Int, onGround: Boolean): PlayerWings? {
        inputs.x = state.x
        inputs.y = state.y
        inputs.z = state.z
        inputs.bodyYaw = state.bodyRot
        inputs.age = age
        inputs.pitch = state.elytraRotX
        inputs.yaw = state.elytraRotY
        inputs.roll = state.elytraRotZ
        inputs.walkSpeed = state.walkAnimationSpeed
        inputs.glide = if (state.isFallFlying) state.fallFlyingScale() else 0f
        inputs.swim = state.swimAmount
        inputs.gliding = state.isFallFlying
        inputs.onGround = onGround
        inputs.crouching = state.isCrouching
        inputs.riding = state.isPassenger
        return WingSimulation.step(uuid, inputs, state.distanceToCameraSq)
    }

    // Servers and mods put wings on other items too, through the glider component or the elytra's own model.
    private fun showsWings(state: AvatarRenderState): Boolean {
        val chest = state.chestEquipment
        if (chest.isEmpty || state.isSpectator || state.isBaby) return false
        return chest.has(DataComponents.GLIDER) || hasElytraModel(chest)
    }

    private fun hasElytraModel(chest: ItemStack): Boolean =
        chest.get(DataComponents.EQUIPPABLE)?.assetId()?.orElse(null) == EquipmentAssets.ELYTRA
}
//?}
