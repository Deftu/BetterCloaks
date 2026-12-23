package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import dev.deftu.bettercloaks.core.elytra.WingInputs
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.Avatar
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.equipment.EquipmentAssets

object ModernWings {
    private val inputs = WingInputs()

    @JvmStatic
    fun extract(entity: Avatar, state: AvatarRenderState) {
        state.`bettercloaks$setWings`(if (WingSimulation.active && showsWings(state)) step(entity, state) else null)
    }

    private fun step(entity: Avatar, state: AvatarRenderState): PlayerWings? {
        inputs.x = state.x
        inputs.y = state.y
        inputs.z = state.z
        inputs.bodyYaw = state.bodyRot
        inputs.age = entity.tickCount
        inputs.pitch = state.elytraRotX
        inputs.yaw = state.elytraRotY
        inputs.roll = state.elytraRotZ
        inputs.walkSpeed = state.walkAnimationSpeed
        inputs.glide = if (state.isFallFlying) state.fallFlyingScale() else 0f
        inputs.swim = state.swimAmount
        inputs.gliding = state.isFallFlying
        inputs.onGround = entity.onGround()
        inputs.crouching = state.isCrouching
        inputs.riding = state.isPassenger
        return WingSimulation.step(entity.uuid, inputs, state.distanceToCameraSq)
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
