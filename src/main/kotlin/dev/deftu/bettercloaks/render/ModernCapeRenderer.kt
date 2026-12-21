package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack
import dev.deftu.bettercloaks.core.physics.Submersion
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.tags.FluidTags
import net.minecraft.world.entity.Avatar
import net.minecraft.world.item.Items

object ModernCapeRenderer {
    @JvmStatic
    fun extract(entity: Avatar, state: AvatarRenderState) {
        val geometry = if (state.isInvisible || !state.showCape || state.skin.cape() == null || state.isSpectator || state.chestEquipment.`is`(Items.ELYTRA)) {
            null
        } else {
            val pitch = when {
                state.isFallFlying -> if (state.isAutoSpinAttack) 0f else CapeSimulation.glidePitch(state.fallFlyingScale(), state.xRot)
                state.swimAmount > 0f -> CapeSimulation.swimPitch(state.swimAmount, state.isInWater, state.xRot)
                else -> 0f
            }

            CapeSimulation.step(
                entity.uuid,
                state.x,
                state.y,
                state.z,
                state.bodyRot,
                pitch,
                state.isCrouching,
                submersion(entity, state),
                state.isPassenger,
                state.distanceToCameraSq,
            )
        }

        state.`bettercloaks$setCape`(geometry?.let { it.handle as? CapeSubmission ?: CapeSubmission(it).also { s -> it.handle = s } })
    }

    // Touching water isn't enough: soul sand and mud beside it leave only the feet wet.
    @Suppress("DEPRECATION") // 26.4 deprecates the tag, but its fluid height lookup takes nothing else
    private fun submersion(entity: Avatar, state: AvatarRenderState): Float {
        if (!state.isInWater) return 0f
        val standing = Submersion.of((entity.getFluidHeight(FluidTags.WATER) / state.scale).toFloat())
        return maxOf(standing, state.swimAmount)
    }

    // Poses vanilla's cape model for its body. The layer's parent model may belong to a renderer that
    // isn't drawing this player: WaveyCapes keeps one vanilla cape layer and calls it for everyone.
    @JvmStatic
    @Suppress("LongParameterList") // vanilla's own submit arguments, passed straight on
    fun submitPosed(
        collector: SubmitNodeCollector,
        model: PlayerModel,
        state: AvatarRenderState,
        poseStack: PoseStack,
        renderType: RenderType,
        light: Int,
        outline: Int,
    ): Boolean {
        if (state.`bettercloaks$getCape`() == null) return false
        model.setupAnim(state)
        return submit(collector, model.body, state, poseStack, renderType, light, outline)
    }

    // The chestplate offset is already on the pose: vanilla's cape layer applies it before this call.
    @JvmStatic
    @Suppress("LongParameterList") // vanilla's own submit arguments, passed straight on
    fun submit(
        collector: SubmitNodeCollector,
        body: ModelPart,
        state: AvatarRenderState,
        poseStack: PoseStack,
        renderType: RenderType,
        light: Int,
        outline: Int,
    ): Boolean {
        val submission = state.`bettercloaks$getCape`() ?: return false
        submission.geometry.light = light

        poseStack.pushPose()
        BodyPose.apply(poseStack, body, false)
        collector.submitCustomGeometry(poseStack, renderType, submission)
        val outlineType = if (outline == 0) null else renderType.outline().orElse(null)
        if (outlineType != null) {
            submission.outline.colour = outline
            collector.submitCustomGeometry(poseStack, outlineType, submission.outline)
        }
        poseStack.popPose()
        return true
    }
}
//?}
