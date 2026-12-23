package dev.deftu.bettercloaks.render

//? if <1.21.11 {
/*import dev.deftu.bettercloaks.core.physics.Submersion
import net.minecraft.client.Minecraft
import net.minecraft.client.player.AbstractClientPlayer
//? if >=1.21 {
/^import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.LivingEntityRenderer
import net.minecraft.client.renderer.entity.player.PlayerRenderer
import net.minecraft.tags.FluidTags
import net.minecraft.util.Mth
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Pose
import net.minecraft.world.item.ArmorItem
^///?} else {
import com.mojang.blaze3d.platform.GlStateManager
import dev.deftu.bettercloaks.source.SourcedCapes
import net.minecraft.client.render.model.PlayerModelPart
import net.minecraft.client.render.model.entity.PlayerModel
import net.minecraft.block.LiquidBlock
import net.minecraft.block.material.Material
import net.minecraft.core.BlockPos
import net.minecraft.item.ArmorItem
import net.minecraft.util.Mth
import net.minecraft.world.entity.LivingEntity
import kotlin.math.floor
//?}
import kotlin.math.abs

object ImmediateCapeRenderer {
    private const val MOUNT_TURN = 85f
    private const val MOUNT_EASE = 50f
    private const val MOUNT_SLACK = 0.2f
    //? if >=1.21 {
    /^// Glide pitch eases in over the first ticks of flight, as in the vanilla player renderer.
    private const val GLIDE_RAMP = 100f
    ^///?} else {
    private const val CHEST_ARMOR_SLOT = 2
    private const val GL_SRC_ALPHA = 770
    private const val GL_ONE_MINUS_SRC_ALPHA = 771
    private const val PLAYER_HEIGHT = 1.8
    private val blockPos = BlockPos.MutableBlockPos()
    //?}

    // Runs in place of vanilla's cape draw. It pops vanilla's leaned pose and pushes a fresh one;
    // vanilla's own pop after the call balances it.
    @JvmStatic
    //? if >=1.21 {
    /^fun draw(player: AbstractClientPlayer, partialTick: Float, poseStack: PoseStack, buffer: VertexConsumer, buffers: MultiBufferSource, light: Int): Boolean {
    ^///?} else {
    fun draw(player: AbstractClientPlayer, partialTick: Float, model: PlayerModel): Boolean {
    //?}
        val t = partialTick.toDouble()
        //? if >=1.21 {
        /^val viewPitch = player.getViewXRot(partialTick)
        val swimAmount = player.getSwimAmount(partialTick)
        val pitch = when {
            player.isFallFlying -> if (player.isAutoSpinAttack) 0f else CapeSimulation.glidePitch(flyScale(player, partialTick), viewPitch)
            swimAmount > 0f -> CapeSimulation.swimPitch(swimAmount, player.isInWater, viewPitch)
            else -> 0f
        }
        ^///?}
        // Exactly when setupRotations/applyRotation turns the model over; it skips the flip while dying, spinning or asleep.
        //? if >=1.21 {
        /^val upsideDown = LivingEntityRenderer.isEntityUpsideDown(player) && player.deathTime <= 0 &&
            !player.isAutoSpinAttack && !player.hasPose(Pose.SLEEPING)
        ^///?} else {
        val name = player.name
        val upsideDown = !(player.isAlive && player.isSleeping) && player.deathTime <= 0 && (
            player.isModelPartVisible(PlayerModelPart.CAPE) && (name == "Dinnerbone" || name == "Grumm") || SourcedCapes.upsideDown(player.uuid)
        )
        //?}
        //? if >=1.21 {
        /^val cape = player.skin.capeTexture()
        ^///?} else {
        val cape = player.capeTextureLocation
        //?}
        val yaw = bodyYaw(player, partialTick)
        val geometry = CapeSimulation.step(
            player.uuid,
            //? if >=1.21 {
            /^Mth.lerp(t, player.xo, player.x),
            Mth.lerp(t, player.yo, player.y),
            Mth.lerp(t, player.zo, player.z),
            yaw,
            pitch,
            Mth.wrapDegrees(Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot) - yaw),
            viewPitch,
            player.isCrouching,
            upsideDown,
            submersion(player, swimAmount),
            player.isPassenger,
            player.distanceToSqr(Minecraft.getInstance().gameRenderer.mainCamera.position),
            ^///?} else {
            player.lastX + (player.x - player.lastX) * t,
            player.lastY + (player.y - player.lastY) * t,
            player.lastZ + (player.z - player.lastZ) * t,
            yaw,
            0f,
            Mth.wrapDegrees(turn(player.yHeadRotO, player.headYaw, partialTick) - yaw),
            player.xRotO + (player.xRot - player.xRotO) * partialTick,
            player.isSneaking,
            upsideDown,
            submersion(player),
            player.isRiding,
            player.squaredDistanceTo(Minecraft.getInstance().player),
            //?}
            cape,
        ) ?: return false

        //? if >=1.21 {
        /^val chestplate = player.getItemBySlot(EquipmentSlot.CHEST).item is ArmorItem
        ^///?} else {
        val chestplate = player.getArmor(CHEST_ARMOR_SLOT)?.item is ArmorItem
        //?}

        //? if >=1.21 {
        /^geometry.light = light
        poseStack.popPose()
        poseStack.pushPose()
        // Not the layer's own model: WaveyCapes keeps one vanilla cape layer and calls it for both arm widths.
        val renderer = Minecraft.getInstance().entityRenderDispatcher.getRenderer(player) as PlayerRenderer
        BodyPose.apply(poseStack, renderer.model.body, chestplate)
        val target = if (geometry.translucent && cape != null) buffers.getBuffer(geometry.translucentType.of(cape)) else buffer
        CapeVertexWriter.draw(geometry, poseStack.last(), target)
        // Not the armour glint type: its view offset only lines up with armour, and its EQUAL depth test would miss the cape.
        if (geometry.glint) CapeVertexWriter.draw(geometry, poseStack.last(), buffers.getBuffer(RenderType.entityGlintDirect()))
        val glow = cape?.let(CapeGlows::of)
        if (glow != null) CapeVertexWriter.draw(geometry, poseStack.last(), buffers.getBuffer(glow), light = CapeGlows.FULL_BRIGHT)
        ^///?} else {
        GlStateManager.popMatrix()
        GlStateManager.pushMatrix()
        BodyPose.apply(model.body, player.isSneaking, chestplate)
        if (geometry.translucent) {
            GlStateManager.enableBlend()
            GlStateManager.blendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
            LegacyTranslucentCape.draw(geometry)
            GlStateManager.disableBlend()
        } else {
            CapeVertexWriter.draw(geometry)
        }

        if (geometry.glint) LegacyCapeGlint.draw(geometry, player.tickCount + partialTick)
        //?}
        return true
    }

    // As the player renderer turns the body: on a living mount it follows the mount, and the head within limits.
    fun bodyYaw(player: AbstractClientPlayer, partialTick: Float): Float {
        //? if >=1.21 {
        /^val mount = player.vehicle as? LivingEntity ?: return Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot)
        val head = Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot)
        val body = Mth.rotLerp(partialTick, mount.yBodyRotO, mount.yBodyRot)
        ^///?} else {
        val mount = player.vehicle as? LivingEntity ?: return turn(player.lastBodyYaw, player.bodyYaw, partialTick)
        val head = turn(player.yHeadRotO, player.headYaw, partialTick)
        val body = turn(mount.lastBodyYaw, mount.bodyYaw, partialTick)
        //?}
        val offset = Mth.wrapDegrees(head - body).coerceIn(-MOUNT_TURN, MOUNT_TURN)
        return head - offset + if (abs(offset) > MOUNT_EASE) offset * MOUNT_SLACK else 0f
    }

    //? if >=1.21 {
    /^fun flyScale(player: AbstractClientPlayer, partialTick: Float): Float {
        val ticks = player.fallFlyingTicks + partialTick
        return Mth.clamp(ticks * ticks / GLIDE_RAMP, 0f, 1f)
    }
    ^///?} else {
    private fun turn(from: Float, to: Float, t: Float) = from + Mth.wrapDegrees(to - from) * t
    //?}

    // Touching water isn't enough: soul sand and mud beside it leave only the feet wet.
    //? if >=1.21 {
    /^private fun submersion(player: AbstractClientPlayer, swimAmount: Float): Float {
        if (!player.isInWater) return 0f
        return maxOf(Submersion.of((player.getFluidHeight(FluidTags.WATER) / player.scale).toFloat()), swimAmount)
    }
    ^///?} else {
    private fun submersion(player: AbstractClientPlayer): Float {
        if (!player.isInWater) return 0f
        val feet = player.boundingBox.minY
        val x = floor(player.x).toInt()
        val z = floor(player.z).toInt()
        var surface = feet
        for (y in floor(feet).toInt()..floor(feet + PLAYER_HEIGHT).toInt()) {
            val state = player.world.getBlockState(blockPos.set(x, y, z))
            if (state.block.material == Material.WATER) surface = y + 1.0 - LiquidBlock.getHeightLoss(state.get(LiquidBlock.LEVEL))
        }

        return Submersion.of((surface - feet).toFloat())
    }
    //?}
}
*///?}
