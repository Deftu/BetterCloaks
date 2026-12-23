package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack
import dev.deftu.bettercloaks.core.physics.Submersion
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.tags.FluidTags
import net.minecraft.world.entity.Avatar
import net.minecraft.world.entity.Pose
import net.minecraft.world.item.Items
import java.util.UUID
//? if >=26.3 {
import net.minecraft.client.Minecraft
//?}

object ModernCapeRenderer {
    // Glint depth-tests EQUAL against the cape, so it goes in a later order, as vanilla does for armour.
    private const val OVERLAY_ORDER = 1

    @JvmStatic
    fun extract(entity: Avatar, state: AvatarRenderState) = dress(state, entity.uuid, submersion(entity, state))

    /** Gives the player drawn from [state] cloth, if they wear a cape. */
    fun dress(state: AvatarRenderState, uuid: UUID, submersion: Float = 0f) {
        val geometry = if (state.isInvisible || !state.showCape || state.skin.cape() == null || state.isSpectator || state.chestEquipment.`is`(Items.ELYTRA)) {
            null
        } else {
            val pitch = when {
                state.isFallFlying -> if (state.isAutoSpinAttack) 0f else CapeSimulation.glidePitch(state.fallFlyingScale(), state.xRot)
                state.swimAmount > 0f -> CapeSimulation.swimPitch(state.swimAmount, state.isInWater, state.xRot)
                else -> 0f
            }

            // setupRotations skips the flip while dying, riptide spinning or asleep.
            val upsideDown = state.isUpsideDown && state.deathTime <= 0f && !state.isAutoSpinAttack && !state.hasPose(Pose.SLEEPING)
            CapeSimulation.step(
                uuid,
                state.x,
                state.y,
                state.z,
                state.bodyRot,
                pitch,
                state.yRot,
                state.xRot,
                state.isCrouching,
                upsideDown,
                submersion,
                state.isPassenger,
                state.distanceToCameraSq,
                state.skin.cape()?.texturePath(),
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
        val cape = state.skin.cape()
        val geometry = submission.geometry
        val type = when {
            cape == null -> renderType

            geometry.translucent -> geometry.translucentType.of(cape.texturePath())

            //? if >=26.3 {
            geometry.glint -> RenderTypes.entitySolidGlint(cape.texturePath())

            //?}
            else -> renderType
        }
        collector.submitCustomGeometry(poseStack, type, submission)
        val outlineType = if (outline == 0) null else type.outline().orElse(null)
        if (outlineType != null) {
            submission.outline.colour = outline
            collector.submitCustomGeometry(poseStack, outlineType, submission.outline)
        }

        if (geometry.glint && glintPass(geometry)) collector.order(OVERLAY_ORDER).submitCustomGeometry(poseStack, glintType(), submission)
        val glow = cape?.let { CapeGlows.of(it.texturePath()) }
        if (glow != null) collector.order(OVERLAY_ORDER).submitCustomGeometry(poseStack, glow, submission.glow)
        poseStack.popPose()
        return true
    }

    // Newer versions draw a solid cape and its glint together. Improved Transparency has no pipeline for a
    // separate glint pass and crashes on one, so a see-through cape goes without.
    @Suppress("UnusedParameter") // older versions always need the pass
    private fun glintPass(geometry: CapeGeometry): Boolean =
        //? if >=26.3 {
        geometry.translucent && !Minecraft.getInstance().gameRenderer.useImprovedTransparency()
        //?} else {
        /*true
        *///?}

    // Vanilla's armour glint types add a view offset that only lines up with armour render types. These
    // carry none, so their EQUAL depth test matches the cape's entitySolid pass.
    private fun glintType(): RenderType =
        //? if >=26.3 {
        RenderTypes.patternedShieldGlint()
        //?} else {
        /*RenderTypes.entityGlint()
        *///?}
}
//?}
