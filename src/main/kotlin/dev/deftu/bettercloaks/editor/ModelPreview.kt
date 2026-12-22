package dev.deftu.bettercloaks.editor

//? if <1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderTarget
import dev.deftu.bettercloaks.editor.view.PartPose
import dev.deftu.bettercloaks.editor.view.SkinPixels
import dev.deftu.bettercloaks.editor.view.ViewProjection
import dev.deftu.bettercloaks.render.BodyPose
import dev.deftu.bettercloaks.render.CapeGeometry
import dev.deftu.bettercloaks.source.TextureId
import net.minecraft.client.Minecraft
import kotlin.math.PI
//? if >=1.21 {
/^import com.mojang.blaze3d.platform.Lighting
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.blaze3d.vertex.VertexSorting
import dev.deftu.bettercloaks.render.CapeVertexWriter
import net.minecraft.client.model.ElytraModel
import net.minecraft.client.model.PlayerModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.util.FastColor
import net.minecraft.world.entity.LivingEntity
import org.joml.Matrix4f
import kotlin.math.roundToInt
^///?} else {
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.platform.Lighting
import dev.deftu.bettercloaks.render.LegacyCapeGlint
import dev.deftu.bettercloaks.render.LegacyTranslucentCape
import net.minecraft.client.render.model.Model
import net.minecraft.client.render.model.ModelPart
import net.minecraft.client.render.model.entity.PlayerModel
import org.lwjgl.BufferUtils
//?}

//? if >=1.21 {
/^private typealias PreviewModel = PlayerModel<LivingEntity>
^///?} else {
private typealias PreviewModel = PlayerModel
//?}

/^*
 * The editor's player drawn straight from vanilla's player model, as this version's player
 * renderer needs a real entity in a world. The scene poses the limbs and the model copies them.
 ^/
class ModelPreview(private val scene: PreviewScene, private val textures: EditorTextures) : AutoCloseable {
    private val mc = Minecraft.getInstance()
    private val skin = PreviewTexture(SKIN_PATH)
    private val matrix = FloatArray(MATRIX)
    //? if >=1.21 {
    /^private var wide: PreviewModel? = null
    private var narrow: PreviewModel? = null
    private val pose = PoseStack()
    private val normals = FloatArray(NORMALS)
    private val projection = Matrix4f()
    private var wings: ElytraModel<LivingEntity>? = null
    private var consumer: VertexConsumer? = null
    private var colour = WHITE
    ^///?} else {
    private val buffer = BufferUtils.createFloatBuffer(MATRIX)
    private val start = System.nanoTime()
    //?}

    @Suppress("LongParameterList", "UnusedParameter") // same frame call as the avatar renderer, which needs the target
    fun draw(target: RenderTarget, width: Int, height: Int, view: ViewProjection, geometry: CapeGeometry, capeId: TextureId): Boolean {
        val pixels = textures.skin ?: return false
        skin.update(pixels.argb, SkinPixels.SIZE, SkinPixels.SIZE, 0)
        val model = model(pixels.slim)
        if (scene.player.walk(scene.stride, scene.swingAmount, pixels.slim)) scene.posed()
        pose(model)
        begin(view, width.toFloat(), height.toFloat())
        val opacity = scene.bodyOpacity
        if (opacity >= 1f) drawBody(model, opacity)
        if (scene.wear == PreviewWear.CAPE) drawCape(model, geometry, capeId) else drawWings(capeId)
        // A faded body writes depth too, so it goes last to leave what's behind it showing.
        if (opacity > 0f && opacity < 1f) {
            //? if >=1.21 {
            /^// The glint has a buffer of its own that would otherwise draw after the body, and lose to its depth.
            mc.renderBuffers().bufferSource().endBatch()
            ^///?}
            drawBody(model, opacity)
        }
        end()
        return true
    }

    private fun model(slim: Boolean): PreviewModel {
        val existing = if (slim) narrow else wide
        if (existing != null) return existing
        //? if >=1.21 {
        /^val created = PlayerModel<LivingEntity>(mc.entityModels.bakeLayer(if (slim) ModelLayers.PLAYER_SLIM else ModelLayers.PLAYER), slim)
        ^///?} else {
        val created = PlayerModel(0f, slim)
        //?}
        if (slim) narrow = created else wide = created
        return created
    }

    private fun pose(model: PreviewModel) {
        val parts = scene.player.parts
        copy(parts[2], model.rightArm, model.rightSleeve)
        copy(parts[3], model.leftArm, model.leftSleeve)
        copy(parts[4], model.rightLeg, model.rightPants)
        copy(parts[5], model.leftLeg, model.leftPants)
    }

    private fun copy(from: PartPose, part: ModelPart, layer: ModelPart) {
        set(from, part)
        set(from, layer)
    }

    private fun set(from: PartPose, part: ModelPart) {
        part.x = from.x
        part.y = from.y
        part.z = from.z
        //? if >=1.21 {
        /^part.xRot = from.xRot
        part.yRot = from.yRot
        part.zRot = from.zRot
        ^///?} else {
        part.rotationX = from.xRot
        part.rotationY = from.yRot
        part.rotationZ = from.zRot
        //?}
    }

    // The target's depth only spans what the cloth can reach, so the projection follows the zoom.
    private fun begin(view: ViewProjection, width: Float, height: Float) {
        val range = view.scale * DEPTH_RANGE + 1f
        view.modelToScreen(matrix)
        //? if >=1.21 {
        /^view.modelNormals(normals)
        pose.last().pose().set(matrix)
        pose.last().normal().set(normals)
        RenderSystem.setProjectionMatrix(projection.setOrtho(0f, width, height, 0f, -range, range), VertexSorting.ORTHOGRAPHIC_Z)
        Lighting.setupForEntityInInventory()
        ^///?} else {
        GlStateManager.matrixMode(GL_PROJECTION)
        GlStateManager.loadIdentity()
        GlStateManager.ortho(0.0, width.toDouble(), height.toDouble(), 0.0, -range.toDouble(), range.toDouble())
        GlStateManager.matrixMode(GL_MODELVIEW)
        // The inventory's light, fixed to the screen whatever way the model turns.
        GlStateManager.loadIdentity()
        GlStateManager.scalef(-1f, 1f, 1f)
        GlStateManager.rotatef(HALF_TURN, 0f, 0f, 1f)
        GlStateManager.rotatef(LIGHT_TURN, 0f, 1f, 0f)
        Lighting.turnOn()
        GlStateManager.loadIdentity()
        buffer.clear()
        buffer.put(matrix).flip()
        GlStateManager.multMatrix(buffer)
        GlStateManager.enableDepthTest()
        GlStateManager.depthMask(true)
        GlStateManager.disableCull()
        GlStateManager.enableRescaleNormal()
        blend()
        GlStateManager.enableAlphaTest()
        GlStateManager.alphaFunc(GL_GREATER, ALPHA_CUTOFF)
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        //?}
    }

    private fun drawBody(model: PreviewModel, opacity: Float) {
        //? if >=1.21 {
        /^consumer = mc.renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucent(skin.id))
        colour = FastColor.ARGB32.color((opacity * OPAQUE).roundToInt(), WHITE)
        ^///?} else {
        mc.textureManager.bind(skin.id)
        blend()
        GlStateManager.color4f(1f, 1f, 1f, opacity)
        //?}
        part(model.head)
        part(model.hat)
        part(model.body)
        part(model.jacket)
        part(model.rightArm)
        part(model.rightSleeve)
        part(model.leftArm)
        part(model.leftSleeve)
        part(model.rightLeg)
        part(model.rightPants)
        part(model.leftLeg)
        part(model.leftPants)
    }

    //? if >=1.21 {
    /^private fun part(part: ModelPart) {
        part.render(pose, consumer ?: return, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour)
    }
    ^///?} else {
    private fun part(part: ModelPart) = part.render(MODEL_SCALE)

    // The UI and the glint both leave blending however their last draw needed it.
    private fun blend() {
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
    }
    //?}

    private fun drawCape(model: PreviewModel, geometry: CapeGeometry, capeId: TextureId) {
        //? if >=1.21 {
        /^val buffers = mc.renderBuffers().bufferSource()
        pose.pushPose()
        BodyPose.apply(pose, model.body, false)
        CapeVertexWriter.draw(geometry, pose.last(), buffers.getBuffer(RenderType.entityTranslucent(capeId)))
        if (geometry.glint) CapeVertexWriter.draw(geometry, pose.last(), buffers.getBuffer(RenderType.entityGlintDirect()))
        pose.popPose()
        ^///?} else {
        mc.textureManager.bind(capeId)
        GlStateManager.pushMatrix()
        BodyPose.apply(model.body, false, false)
        LegacyTranslucentCape.draw(geometry)
        if (geometry.glint) LegacyCapeGlint.draw(geometry, (System.nanoTime() - start) / NANOS_PER_TICK)
        GlStateManager.popMatrix()
        //?}
    }

    // What the elytra layer draws for an elytra textured from the cape.
    private fun drawWings(capeId: TextureId) {
        //? if >=1.21 {
        /^val model = wings ?: ElytraModel<LivingEntity>(mc.entityModels.bakeLayer(ModelLayers.ELYTRA)).also {
            it.young = false
            wings = it
        }
        pose.pushPose()
        pose.translate(0f, 0f, WINGS_PUSH)
        model.renderToBuffer(pose, mc.renderBuffers().bufferSource().getBuffer(RenderType.armorCutoutNoCull(capeId)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY)
        pose.popPose()
        ^///?} else {
        mc.textureManager.bind(capeId)
        GlStateManager.pushMatrix()
        GlStateManager.translatef(0f, 0f, WINGS_PUSH)
        leftWing.render(MODEL_SCALE)
        rightWing.render(MODEL_SCALE)
        GlStateManager.popMatrix()
        //?}
    }

    private fun end() {
        //? if >=1.21 {
        /^mc.renderBuffers().bufferSource().endBatch()
        ^///?} else {
        Lighting.turnOff()
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        GlStateManager.disableBlend()
        GlStateManager.disableRescaleNormal()
        GlStateManager.enableCull()
        //?}
    }

    override fun close() {
        skin.close()
    }

    private companion object {
        const val MATRIX = 16
        const val SKIN_PATH = "editor/preview_skin"

        // Far enough either side of the target, in model pixels, for anything the cloth can reach.
        const val DEPTH_RANGE = 48f

        // The elytra layer pushes the wings this far back, in blocks.
        const val WINGS_PUSH = 0.125f
        const val WING_TILT = (PI / 12).toFloat()

        //? if >=1.21 {
        /^const val NORMALS = 9
        const val FULL_BRIGHT = 0xF000F0
        const val WHITE = -1
        const val OPAQUE = 255
        ^///?} else {
        const val MODEL_SCALE = 0.0625f
        const val NANOS_PER_TICK = 50_000_000f
        const val GL_PROJECTION = 5889
        const val GL_MODELVIEW = 5888
        const val GL_GREATER = 516
        const val GL_ONE = 1
        const val GL_SRC_ALPHA = 770
        const val GL_ONE_MINUS_SRC_ALPHA = 771
        const val ALPHA_CUTOFF = 0.1f
        const val HALF_TURN = 180f
        const val LIGHT_TURN = 135f
        const val LEFT_WING_X = 5f
        const val WING_U = 22
        const val WING_WIDTH = 10
        const val WING_HEIGHT = 20
        const val WING_DEPTH = 2
        const val WING_GROWTH = 1f

        // These parts never free the display lists they compile, so every preview shares one set.
        private var wide: PreviewModel? = null
        private var narrow: PreviewModel? = null
        private val wingModel = object : Model() {}
        private val leftWing = wing(LEFT_WING_X, -WING_TILT, false)
        private val rightWing = wing(-LEFT_WING_X, WING_TILT, true)

        // 1.8.9 has no elytra: these are the later ElytraModel's wings, standing at rest, on the cape layout.
        private fun wing(x: Float, tilt: Float, mirrored: Boolean): ModelPart = ModelPart(wingModel, WING_U, 0).apply {
            flipped = mirrored
            addBox(if (mirrored) 0f else -WING_WIDTH.toFloat(), 0f, 0f, WING_WIDTH, WING_HEIGHT, WING_DEPTH, WING_GROWTH)
            this.x = x
            rotationX = WING_TILT
            rotationZ = tilt
        }
        //?}
    }
}
*///?}
