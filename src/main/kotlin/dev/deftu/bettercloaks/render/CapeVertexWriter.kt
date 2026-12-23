package dev.deftu.bettercloaks.render

import dev.deftu.bettercloaks.core.mesh.CapeVertexSink
//? if >=1.21 {
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.texture.OverlayTexture
import org.joml.Vector3f
//?} else {
/*import com.mojang.blaze3d.vertex.BufferBuilder
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import kotlin.math.sqrt
*///?}

// Only used on the render thread, one cape or wing at a time.
object CapeVertexWriter : CapeVertexSink {
    private const val PX_PER_BLOCK = 16f
    //? if >=1.21 {
    private const val WHITE = -1

    private var pose: PoseStack.Pose? = null
    private var buffer: VertexConsumer? = null
    private var light = 0
    private var overlay = 0
    private var colour = 0
    private val position = Vector3f()
    private val normal = Vector3f()
    //?} else {
    /*private const val GL_QUADS = 7
    private const val QUAD_CORNERS = 4

    private var buffer: BufferBuilder? = null
    private var nx = 0f
    private var ny = 0f
    private var nz = 0f
    private var sumX = 0f
    private var sumY = 0f
    private var sumZ = 0f
    private var corners = 0
    *///?}

    //? if >=1.21 {
    fun draw(geometry: CapeGeometry, pose: PoseStack.Pose, buffer: VertexConsumer, colour: Int = WHITE, light: Int = geometry.light) {
        begin(pose, buffer, light, OverlayTexture.NO_OVERLAY, colour)
        geometry.emit(this)
        end()
    }

    fun begin(pose: PoseStack.Pose, buffer: VertexConsumer, light: Int, overlay: Int, colour: Int) {
        this.pose = pose
        this.buffer = buffer
        this.light = light
        this.overlay = overlay
        this.colour = colour
    }

    fun end() {
        pose = null
        buffer = null
    }
    //?} else {
    /*fun draw(geometry: CapeGeometry) {
        val tesselator = Tesselator.getInstance()
        val target = tesselator.buffer
        target.begin(GL_QUADS, DefaultVertexFormat.POSITION_TEX_NORMAL)
        buffer = target
        corners = 0
        geometry.emit(this)
        buffer = null
        tesselator.end()
    }
    *///?}

    override fun normal(nx: Float, ny: Float, nz: Float) {
        //? if >=1.21 {
        pose?.transformNormal(nx, ny, nz, normal)
        //?} else {
        /*this.nx = nx
        this.ny = ny
        this.nz = nz
        *///?}
    }

    override fun vertex(x: Float, y: Float, z: Float, u: Float, v: Float) {
        //? if >=1.21 {
        pose?.pose()?.transformPosition(x / PX_PER_BLOCK, y / PX_PER_BLOCK, z / PX_PER_BLOCK, position)
        buffer?.addVertex(position.x, position.y, position.z, colour, u, v, overlay, light, normal.x, normal.y, normal.z)
        //?} else {
        /*val target = buffer ?: return
        target.vertex((x / PX_PER_BLOCK).toDouble(), (y / PX_PER_BLOCK).toDouble(), (z / PX_PER_BLOCK).toDouble())
            .texture(u.toDouble(), v.toDouble())
            .normal(0f, 0f, 0f)
            .nextVertex()
        sumX += nx
        sumY += ny
        sumZ += nz
        if (++corners < QUAD_CORNERS) return

        // 1.8.9's BufferBuilder.normal casts each component to int before scaling, so anything but ±1
        // becomes 0 and the cape goes dark. postNormal packs correctly, once per quad.
        val len = sqrt(sumX * sumX + sumY * sumY + sumZ * sumZ)
        if (len > 0f) target.postNormal(sumX / len, sumY / len, sumZ / len)
        sumX = 0f
        sumY = 0f
        sumZ = 0f
        corners = 0
        *///?}
    }
}
