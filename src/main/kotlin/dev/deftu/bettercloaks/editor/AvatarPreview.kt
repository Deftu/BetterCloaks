package dev.deftu.bettercloaks.editor

//? if >=1.21.11 {
import com.mojang.blaze3d.ProjectionType
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.Lighting
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import dev.deftu.bettercloaks.editor.view.ElytraMesh
import dev.deftu.bettercloaks.editor.view.PartPose
import dev.deftu.bettercloaks.editor.view.ViewProjection
import dev.deftu.bettercloaks.render.CapeGeometry
import dev.deftu.bettercloaks.render.CapeSubmission
import dev.deftu.bettercloaks.render.ModernCapeRenderer
import dev.deftu.bettercloaks.source.CapeSkins
import dev.deftu.bettercloaks.source.TextureId
import net.minecraft.client.Minecraft
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.`object`.equipment.ElytraModel
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.SubmitNodeStorage
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.util.ARGB
import net.minecraft.world.entity.player.PlayerModelType
import net.minecraft.world.entity.player.PlayerSkin
import net.minecraft.world.phys.Vec3
import org.joml.Quaternionf
import kotlin.math.PI
import kotlin.math.roundToInt
//? if >=26.1 {
import net.minecraft.client.renderer.Projection
import net.minecraft.client.renderer.ProjectionMatrixBuffer
import net.minecraft.client.renderer.state.level.CameraRenderState
//?} else {
/*import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer
import net.minecraft.client.renderer.state.CameraRenderState
import org.joml.Matrix4f
*///?}
//? if >=26.3 {
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher
import java.util.Optional
import java.util.OptionalDouble
import java.util.function.Supplier
//?} else {
/*import net.minecraft.client.renderer.entity.player.AvatarRenderer
*///?}
//? if >=26.4 {
import net.minecraft.client.renderer.RenderPassLayouts
//?}

/**
 * The editor's player through vanilla's avatar renderer, from a render state built by hand so it
 * needs no world. Copies the limb poses vanilla used into the scene.
 */
class AvatarPreview(private val scene: PreviewScene) : AutoCloseable {
    private val mc = Minecraft.getInstance()
    private val matrix = FloatArray(MATRIX)
    private val normals = FloatArray(NORMALS)
    private val pose = PoseStack()
    //? if >=26.2 {
    private val storage = SubmitNodeStorage()
    //?}
    private val camera = CameraRenderState().apply {
        orientation = Quaternionf().rotateY(PI.toFloat())
        pos = Vec3.ZERO
        //? if <26.1 {
        /*entityPos = Vec3.ZERO
        *///?}
    }
    private val state = AvatarRenderState().apply {
        lightCoords = FULL_BRIGHT
        bodyRot = FACING_AWAY
    }
    private val ownSkin = mc.skinManager.get(mc.gameProfile)
    private val defaultSkin = DefaultPlayerSkin.get(mc.user.profileId)
    private var baseSkin: PlayerSkin? = null
    private var cape: TextureId? = null
    private var wings: ElytraModel? = null
    private var submission: CapeSubmission? = null
    //? if >=26.1 {
    private val projection = Projection()
    private var projectionBuffer: ProjectionMatrixBuffer? = null
    //?} else {
    /*private val projection = Matrix4f()
    private var projectionBuffer: PerspectiveProjectionMatrixBuffer? = null
    *///?}

    @Suppress("LongParameterList") // one frame: where to draw, the camera and what to wear
    fun draw(target: RenderTarget, width: Int, height: Int, view: ViewProjection, geometry: CapeGeometry, capeId: TextureId): Boolean {
        //? if >=26.3 {
        val colour = target.colorTextureView ?: return false
        val depth = target.depthTextureView ?: return false
        //?}
        prepareState(geometry, capeId)
        view.entityToScreen(matrix)
        view.entityNormals(normals)
        pose.last().pose().set(matrix)
        pose.last().normal().set(normals)
        setProjection(view, width.toFloat(), height.toFloat())
        //? if >=26.2 {
        mc.gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI)
        //?} else {
        /*mc.gameRenderer.lighting.setupFor(Lighting.Entry.ENTITY_IN_UI)
        val storage = mc.gameRenderer.featureRenderDispatcher.submitNodeStorage
        *///?}

        if (scene.bodyOpacity >= 1f) {
            mc.entityRenderDispatcher.submit(state, camera, 0.0, 0.0, 0.0, pose, storage)
        } else {
            submitFaded(view, storage, capeId)
        }

        copyPose()
        if (scene.wear == PreviewWear.ELYTRA) submitWings(view, storage, capeId)
        //? if >=26.3 {
        mc.gameRenderer.featureRenderDispatcher().prepareFrame(storage).use { prepared ->
            RenderSystem.getDevice().createCommandEncoder()
                //? if >=26.4 {
                .createRenderPass(PASS_LABEL, RenderPassLayouts.COLOR_DEPTH, colour, Optional.empty(), depth, OptionalDouble.empty())
                //?} else {
                /*.createRenderPass(PASS_LABEL, colour, Optional.empty(), depth, OptionalDouble.empty())
                *///?}
                .use { pass ->
                    RenderSystem.bindDefaultUniforms(pass)
                    FeatureRenderDispatcher.renderAllFeatures(pass, prepared)
                }
        }
        //?} else if >=26.2 {
        /*mc.gameRenderer.featureRenderDispatcher().renderAllFeatures(storage)
        *///?} else {
        /*drawSubmitted()
        *///?}

        return true
    }

    //? if <26.2 {
    /*private fun drawSubmitted() {
        mc.gameRenderer.featureRenderDispatcher.renderAllFeatures()
        mc.renderBuffers().bufferSource().endBatch()
    }
    *///?}

    // The target's depth only spans what the cloth can reach, so the projection follows the zoom.
    private fun setProjection(view: ViewProjection, width: Float, height: Float) {
        val range = view.scale * DEPTH_RANGE + 1f
        //? if >=26.1 {
        val buffer = projectionBuffer ?: ProjectionMatrixBuffer(PROJECTION_LABEL).also { projectionBuffer = it }
        projection.setupOrtho(-range, range, width, height, true)
        //?} else {
        /*val buffer = projectionBuffer ?: PerspectiveProjectionMatrixBuffer(PROJECTION_LABEL).also { projectionBuffer = it }
        projection.setOrtho(0f, width, height, 0f, -range, range)
        *///?}
        RenderSystem.setProjectionMatrix(buffer.getBuffer(projection), ProjectionType.ORTHOGRAPHIC)
    }

    private fun prepareState(geometry: CapeGeometry, capeId: TextureId) {
        val base = ownSkin.getNow(null)?.orElse(null) ?: defaultSkin
        if (base !== baseSkin || capeId != cape) {
            baseSkin = base
            cape = capeId
            state.skin = CapeSkins.withCape(base, capeId, true)
            scene.slim = base.model() == PlayerModelType.SLIM
        }

        state.showCape = scene.wear == PreviewWear.CAPE
        // Vanilla only leans the body forward once it has been gliding for a while, which this never says it has.
        state.isFallFlying = scene.flying
        state.elytraRotX = if (scene.flying) ElytraMesh.GLIDE_PITCH else ElytraMesh.TILT
        state.elytraRotZ = if (scene.flying) -ElytraMesh.GLIDE_ROLL else -ElytraMesh.TILT
        state.walkAnimationPos = scene.stride / WALK_RATE
        state.walkAnimationSpeed = scene.swingAmount
        val current = submission?.takeIf { it.geometry === geometry } ?: CapeSubmission(geometry).also { submission = it }
        state.`bettercloaks$setCape`(current)
    }

    // Vanilla drops the cape along with an invisible body, so the parts are submitted one by one. The
    // body goes last: it writes depth, and would cut out whatever is drawn behind it later.
    private fun submitFaded(view: ViewProjection, storage: SubmitNodeStorage, capeId: TextureId) {
        val model = playerModel()
        model.setupAnim(state)
        view.modelToScreen(matrix)
        view.modelNormals(normals)
        pose.last().pose().set(matrix)
        pose.last().normal().set(normals)
        if (state.showCape) {
            ModernCapeRenderer.submit(storage, model.body, state, pose, RenderTypes.entityTranslucent(capeId), FULL_BRIGHT, 0)
        }

        val alpha = (scene.bodyOpacity * OPAQUE).roundToInt()
        if (alpha == 0) return
        //? if <26.2 {
        /*// The glint has a buffer of its own that would otherwise draw after the body, and lose to its depth.
        drawSubmitted()
        *///?}
        storage.order(BODY_ORDER).submitModel(
            model,
            state,
            pose,
            RenderTypes.entityTranslucent(state.skin.body().texturePath()),
            FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY,
            ARGB.white(alpha),
            null,
            0,
            //? if <26.3 {
            /*null,
            *///?}
        )
    }

    // What WingsLayer submits for an elytra textured from the cape. Item components only exist
    // once a world has loaded, so an elytra ItemStack can't drive the real layer on the title screen.
    private fun submitWings(view: ViewProjection, storage: SubmitNodeStorage, capeId: TextureId) {
        val model = wings ?: ElytraModel(mc.entityModels.bakeLayer(ModelLayers.ELYTRA)).also { wings = it }
        view.modelToScreen(matrix)
        view.modelNormals(normals)
        pose.pushPose()
        pose.last().pose().set(matrix)
        pose.last().normal().set(normals)
        pose.translate(0f, 0f, WINGS_PUSH)
        storage.order(0).submitModel(
            model,
            state,
            pose,
            RenderTypes.armorCutoutNoCull(capeId),
            FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY,
            WHITE,
            null,
            0,
            //? if <26.3 {
            /*null,
            *///?}
        )
        pose.popPose()
    }

    private fun playerModel(): PlayerModel =
        //? if >=26.3 {
        mc.entityRenderDispatcher.getRenderer(state).model
        //?} else {
        /*(mc.entityRenderDispatcher.getRenderer(state) as AvatarRenderer<*>).model
        *///?}

    private fun copyPose() {
        val model = playerModel()
        val parts = scene.player.parts
        var moved = copy(model.head, parts[0])
        moved = copy(model.body, parts[1]) || moved
        moved = copy(model.rightArm, parts[2]) || moved
        moved = copy(model.leftArm, parts[3]) || moved
        moved = copy(model.rightLeg, parts[4]) || moved
        moved = copy(model.leftLeg, parts[5]) || moved
        if (moved) scene.posed()
    }

    private fun copy(part: ModelPart, into: PartPose): Boolean = into.set(part.x, part.y, part.z, part.xRot, part.yRot, part.zRot)

    override fun close() {
        projectionBuffer?.close()
        projectionBuffer = null
    }

    private companion object {
        const val MATRIX = 16
        const val NORMALS = 9
        const val FULL_BRIGHT = 0xF000F0

        // Vanilla turns the model by 180 - bodyRot, so this leaves it in model space, back to +z.
        const val FACING_AWAY = 180f

        // HumanoidModel swings limbs by cos(walkAnimationPos * 0.6662).
        const val WALK_RATE = 0.6662f

        // Far enough either side of the target, in model pixels, for anything the cloth can reach.
        const val DEPTH_RANGE = 48f

        const val WHITE = -1
        const val OPAQUE = 255

        // After the cape, the wings and the glint.
        const val BODY_ORDER = 2

        // WingsLayer pushes the wings this far back, in blocks.
        const val WINGS_PUSH = 0.125f

        const val PROJECTION_LABEL = "bettercloaks_editor_preview"

        //? if >=26.3 {
        val PASS_LABEL = Supplier { "Better Cloaks editor preview" }
        //?}
    }
}
//?}
