package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.core.editor.PixelRect
import dev.deftu.bettercloaks.core.mesh.CapeMesher
import dev.deftu.bettercloaks.core.physics.CapeStyle
import dev.deftu.bettercloaks.core.physics.Cloth
import dev.deftu.bettercloaks.core.physics.ClothInputs
import dev.deftu.bettercloaks.core.physics.WindField
import dev.deftu.bettercloaks.editor.view.CapeFaces
import dev.deftu.bettercloaks.editor.view.DrawList
import dev.deftu.bettercloaks.editor.view.ElytraMesh
import dev.deftu.bettercloaks.editor.view.FacePool
import dev.deftu.bettercloaks.editor.view.FaceScratch
import dev.deftu.bettercloaks.editor.view.PlayerModelMesh
import dev.deftu.bettercloaks.editor.view.PreviewPart
import dev.deftu.bettercloaks.editor.view.SkinPixels
import dev.deftu.bettercloaks.editor.view.TexelSource
import dev.deftu.bettercloaks.editor.view.TexelTriangle
import dev.deftu.bettercloaks.editor.view.ViewProjection
import org.polyfrost.compose.render.RenderContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The game draws the previewed player; this lays the same model out as texels to find and outline what the pointer is over. */
class PreviewScene(
    private val fitElytra: () -> Boolean = { BetterCloaksConfig.settings.wings.fitted },
    private val styleSource: () -> CapeStyle = { BetterCloaksConfig.settings.style },
) {
    /** The frame shown on the cape or elytra as row-major ARGB, [frameWidth] texels wide. */
    var frame: IntArray? = null
        private set
    var frameWidth = 0
        private set

    /** The arm width of the model that's drawn, when it isn't the [skin]'s own. */
    internal var slim: Boolean? = null
        set(value) {
            if (value == field) return
            field = value
            dirty = true
        }

    /** The skin on the body, for its arm width and see-through outer layer. */
    var skin: SkinPixels? = null
        set(value) {
            if (value === field) return
            field = value
            dirty = true
        }

    var wear = PreviewWear.CAPE
        set(value) {
            if (value == field) return
            field = value
            dirty = true
        }

    /** How solid the body looks, from 0 (hidden) to 1. The pointer goes through anything less than solid. */
    var bodyOpacity = 1f
        set(value) {
            if (value == field) return
            field = value
            dirty = true
        }

    var motion = PreviewMotion.STILL
        set(value) {
            if (value == field) return
            field = value
            settled = null
            dirty = true
        }

    /** Whether the player glides on spread wings. */
    val flying get() = motion == PreviewMotion.FLY && wear == PreviewWear.ELYTRA

    /** Posed by whoever draws the model, the way that drew it; call [posed] after it moves. */
    internal val player = PlayerModelMesh()

    private val inputs = ClothInputs()
    private val mesher = CapeMesher()
    internal val elytra = ElytraMesh()
    private val faces = FacePool()
    private val capeFaces = CapeFaces(faces)
    private val draw = DrawList()
    private val view = ViewProjection()
    private val source = TexelSource()
    private val scratch = FaceScratch()

    /** The cloth both the drawn cape and the hit test use; null until the first [advance]. */
    internal var cloth: Cloth? = null
        private set
    private var settled: CapeStyle? = null
    private val wind = FloatArray(2)
    private var pending = 0f

    private var time = 0f

    /** Walk cycle phase in radians and how far the limbs swing, eased in and out. */
    internal var stride = 0f
        private set
    internal var swingAmount = 0f
        private set

    private var yaw = START_YAW
    private var pitch = START_PITCH
    private var zoom = 1f

    // How far the view was dragged, in model pixels.
    private var panX = 0f
    private var panY = 0f
    private var pixelsPerUnit = 1f

    private var dirty = true
    private var laidWidth = 0f
    private var laidHeight = 0f
    private var builtWidth = 0f
    private var builtHeight = 0f

    private var hoverX = Int.MIN_VALUE
    private var hoverY = 0
    private var hoverSize = 1

    /** Outlined along with the hovered texels. */
    var selection: PixelRect? = null
    private var segments = FloatArray(INITIAL_SEGMENTS * 4)
    private var segmentCount = 0
    private var outlinePositions = FloatArray(0)
    private var outlineColors = IntArray(0)
    private var outlineIndices = IntArray(0)
    private val triangle = TexelTriangle()

    /** Light colour of the hover outline; a dark one is drawn under it. */
    var hoverColour = HOVER

    /** Draws the hover outline, over the model the game drew. */
    val submitOutline: (RenderContext) -> Unit = ::drawOutline

    val style: CapeStyle get() = styleSource()

    fun show(frame: IntArray?, width: Int) {
        if (frame !== this.frame || width != frameWidth) dirty = true
        this.frame = frame
        frameWidth = width
    }

    fun turn(dx: Float, dy: Float) {
        yaw = (yaw - dx * TURN_PER_PX) % TAU
        pitch = (pitch + dy * TURN_PER_PX).coerceIn(-MAX_PITCH, MAX_PITCH)
        dirty = true
    }

    /** Slides the view along by screen pixels. */
    fun move(dx: Float, dy: Float) {
        panX = (panX + dx / pixelsPerUnit).coerceIn(-MAX_PAN, MAX_PAN)
        panY = (panY + dy / pixelsPerUnit).coerceIn(-MAX_PAN, MAX_PAN)
        dirty = true
    }

    /** Zooms in for positive [steps] (wheel notches), about the middle of the view. */
    fun zoom(steps: Float) {
        zoom = (zoom * ZOOM_STEP.pow(steps)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        dirty = true
    }

    fun resetView() {
        yaw = START_YAW
        pitch = START_PITCH
        zoom = 1f
        panX = 0f
        panY = 0f
        dirty = true
    }

    /** Points [into] at this scene from a view [width] × [height] pixels big. */
    fun camera(into: ViewProjection, width: Float, height: Float) {
        pixelsPerUnit = minOf(width, height) / (if (flying) FLY_VIEW_SIZE else VIEW_SIZE) * zoom
        into.set(yaw, pitch, pixelsPerUnit, width, height, TARGET_Y, TARGET_Z, panX, panY)
    }

    /** Outlines the brush at texel ([x], [y]) on the model; [x] = [Int.MIN_VALUE] for none. */
    fun setHover(x: Int, y: Int, size: Int) {
        hoverX = x
        hoverY = y
        hoverSize = maxOf(1, size)
    }

    internal fun posed() {
        dirty = true
    }

    fun queue(dt: Float) {
        pending += dt
    }

    /** Runs the time [queue]d since the last step; call once per drawn frame, right before drawing. */
    fun step() {
        val dt = pending
        pending = 0f
        advance(dt)
    }

    fun advance(dt: Float) {
        if (wear == PreviewWear.ELYTRA && elytra.pose(fitElytra(), flying)) dirty = true
        val style = styleSource()
        var current = cloth
        if (current == null || current.cols != style.cols || current.rows != style.rows) {
            current = Cloth(style.cols, style.rows)
            current.reset(inputs, style)
            cloth = current
            settled = null
        }

        time = (time + dt) % SWAY_PERIOD
        var swingTarget = 0f
        when (motion) {
            PreviewMotion.STILL, PreviewMotion.FLY -> {
                calm()
                if (settled !== style) settle(current, style)
            }
            PreviewMotion.WALK -> {
                calm()
                walk(current, style, dt, WALK_SPEED, WALK_SURGE, WALK_SIDE)
                swingTarget = WALK_SWING
                stride += dt * WALK_STRIDE
            }
            PreviewMotion.SPRINT -> {
                calm()
                walk(current, style, dt, SPRINT_SPEED, SPRINT_SURGE, SPRINT_SIDE)
                swingTarget = SPRINT_SWING
                stride += dt * SPRINT_STRIDE
            }
            PreviewMotion.WIND -> {
                WindField.sample(time, WIND_STRENGTH, wind)
                inputs.windZ = abs(wind[0])
                inputs.windX = wind[1]
                current.applyMotion(0f, 0f, 0f, 0f, dt, style)
                current.advance(dt, style, inputs)
                dirty = true
            }
        }

        stride %= TAU
        val swing = swingAmount
        swingAmount += (swingTarget - swingAmount) * minOf(1f, dt * SWING_EASE)
        if (swingTarget == 0f && swingAmount < SWING_REST) swingAmount = 0f
        if (swingAmount != swing) dirty = true
    }

    private fun calm() {
        inputs.windX = 0f
        inputs.windZ = 0f
    }

    // From rest, so the frozen pose doesn't depend on whatever motion came before.
    private fun settle(cloth: Cloth, style: CapeStyle) {
        cloth.reset(inputs, style)
        repeat(SETTLE_CALLS) {
            cloth.applyMotion(0f, 0f, 0f, 0f, SETTLE_DT, style)
            cloth.advance(SETTLE_DT, style, inputs)
        }

        settled = style
        dirty = true
    }

    @Suppress("LongParameterList") // one frame of the scripted walk
    private fun walk(cloth: Cloth, style: CapeStyle, dt: Float, speed: Float, surge: Float, sway: Float) {
        val phase = time / SWAY_PERIOD * TAU
        val forward = -(speed + surge * sin(phase * SURGES))
        val side = sway * sin(phase * SIDE_SWINGS)
        cloth.applyMotion(0f, side * dt, 0f, forward * dt, dt, style)
        cloth.advance(dt, style, inputs)
        dirty = true
    }

    /**
     * Lays the model out for a view [width] × [height] pixels big and outlines the hovered texels.
     * The model is only laid out while something is hovered or hit.
     */
    fun layout(width: Float, height: Float) {
        laidWidth = width
        laidHeight = height
        segmentCount = 0
        val selected = selection
        if (hoverX == Int.MIN_VALUE && selected == null) return
        ensureBuilt()
        if (selected != null) outline(selected.x, selected.y, selected.width, selected.height)
        if (hoverX != Int.MIN_VALUE) outline(hoverX - (hoverSize - 1) / 2, hoverY - (hoverSize - 1) / 2, hoverSize, hoverSize)
        if (segmentCount > 0) writeOutline()
    }

    /**
     * Writes the frontmost cape or elytra texel under ([px], [py]) (in [layout] space) into [out]
     * as x, y on a frame of [textureWidth] × [textureHeight]. False when nothing or the body is
     * there.
     */
    fun hit(px: Float, py: Float, textureWidth: Int, textureHeight: Int, out: IntArray): Boolean {
        val kind = pick(px, py)
        if (kind != PreviewPart.CAPE.toInt() && kind != PreviewPart.ELYTRA.toInt()) return false
        out[0] = draw.texel(0).coerceIn(0, textureWidth - 1)
        out[1] = draw.texel(1).coerceIn(0, textureHeight - 1)
        return true
    }

    /** The part ([PreviewPart.BODY] and so on) nearest the viewer at ([px], [py]), or -1. */
    internal fun pick(px: Float, py: Float): Int {
        if (laidWidth > 0f) ensureBuilt()
        val t = draw.pickNearest(px, py)
        return if (t < 0) NOTHING else draw.kind
    }

    /** Outline pieces drawn for the hovered texels in the last [layout]. */
    internal val outlineSegments get() = segmentCount

    /** The texel coordinates of the last [pick], on the texture of the part it found. */
    internal val pickedU get() = draw.u
    internal val pickedV get() = draw.v

    private fun ensureBuilt() {
        if (!dirty && builtWidth == laidWidth && builtHeight == laidHeight) return
        build(laidWidth, laidHeight)
    }

    private fun build(width: Float, height: Float) {
        builtWidth = width
        builtHeight = height
        dirty = false
        camera(view, width, height)
        source.cape = frame
        source.capeWidth = if (frameWidth > 0) frameWidth else SkinPixels.SIZE
        source.skin = skin?.argb
        draw.clear()
        faces.clear()
        if (bodyOpacity >= 1f) player.emit(faces, slim ?: (skin?.slim == true))
        if (wear == PreviewWear.ELYTRA) {
            elytra.emit(draw, view, source, scratch, maxOf(1, source.capeWidth / SkinPixels.SIZE), bodyOpacity >= 1f)
        } else {
            emitCape()
        }

        for (i in 0 until faces.count) faces[i].emit(draw, view, source, scratch)
        draw.finish()
    }

    private fun emitCape() {
        val current = cloth ?: return
        val style = styleSource()
        capeFaces.width = source.capeWidth.toFloat()
        capeFaces.height = source.capeHeight.toFloat()
        mesher.emit(style.look, current, style.thickness, style.snapStep, true, capeFaces)
    }

    private fun drawOutline(context: RenderContext) {
        if (segmentCount > 0) context.renderer.triangles(outlinePositions, outlineColors, outlineIndices)
    }

    private fun outline(x: Int, y: Int, width: Int, height: Int) {
        val x0 = x.toFloat()
        val y0 = y.toFloat()
        val x1 = x0 + width
        val y1 = y0 + height
        val indices = draw.indices
        val uvs = draw.uvs
        var t = 0
        while (t < draw.drawnIndices) {
            val i0 = indices[t]
            val i1 = indices[t + 1]
            val i2 = indices[t + 2]
            t += 3
            val kind = draw.kindOf(i0)
            if (kind != PreviewPart.CAPE.toInt() && kind != PreviewPart.ELYTRA.toInt()) continue
            triangle.set(uvs, i0, i1, i2, 1f, 1f)
            if (!triangle.overlaps(x0, y0, x1, y1)) continue
            clip(i0, i1, i2, x0, y0, x1, y0)
            clip(i0, i1, i2, x1, y0, x1, y1)
            clip(i0, i1, i2, x1, y1, x0, y1)
            clip(i0, i1, i2, x0, y1, x0, y0)
        }
    }

    // Clips texel-space segment a-b to the current triangle and keeps the part inside, in screen space.
    @Suppress("LongParameterList") // one segment against one triangle
    private fun clip(i0: Int, i1: Int, i2: Int, ax: Float, ay: Float, bx: Float, by: Float) {
        val tri = triangle
        if (abs(tri.area) < MIN_AREA) return
        var from = 0f
        var to = 1f
        for (e in 0 until 3) {
            val fa = tri.weight(e, ax, ay)
            val fb = tri.weight(e, bx, by)
            if (fa < 0f && fb < 0f) return
            if (fa < 0f) from = maxOf(from, fa / (fa - fb))
            if (fb < 0f) to = minOf(to, fa / (fa - fb))
        }

        if (to - from < MIN_SEGMENT) return
        if (segments.size < (segmentCount + 1) * 4) segments = segments.copyOf(segments.size * 2)
        val s = segmentCount * 4
        screen(i0, i1, i2, ax + (bx - ax) * from, ay + (by - ay) * from, s)
        screen(i0, i1, i2, ax + (bx - ax) * to, ay + (by - ay) * to, s + 2)
        segmentCount++
    }

    @Suppress("LongParameterList") // one point through one triangle
    private fun screen(i0: Int, i1: Int, i2: Int, x: Float, y: Float, at: Int) {
        val b0 = triangle.weight(0, x, y)
        val b1 = triangle.weight(1, x, y)
        val b2 = 1f - b0 - b1
        val positions = draw.positions
        segments[at] = b0 * positions[i0 * 2] + b1 * positions[i1 * 2] + b2 * positions[i2 * 2]
        segments[at + 1] = b0 * positions[i0 * 2 + 1] + b1 * positions[i1 * 2 + 1] + b2 * positions[i2 * 2 + 1]
    }

    private fun writeOutline() {
        val vertices = segmentCount * 8
        if (outlineColors.size < vertices + 1) {
            val size = vertices * 2 + 1
            outlinePositions = FloatArray(size * 2)
            outlineColors = IntArray(size)
            outlineIndices = IntArray((size - 1) / 4 * 6)
        }

        var v = 0
        for (s in 0 until segmentCount) v = lineQuad(s, v, SHADOW_WIDTH, SHADOW)
        for (s in 0 until segmentCount) v = lineQuad(s, v, LINE_WIDTH, hoverColour)
        val pad = outlineColors.size - 1
        outlineColors[pad] = 0
        var k = 0
        for (q in 0 until v / 4) {
            val a = q * 4
            outlineIndices[k++] = a
            outlineIndices[k++] = a + 1
            outlineIndices[k++] = a + 2
            outlineIndices[k++] = a
            outlineIndices[k++] = a + 2
            outlineIndices[k++] = a + 3
        }

        outlineIndices.fill(pad, k, outlineIndices.size)
    }

    private fun lineQuad(s: Int, first: Int, width: Float, colour: Int): Int {
        val ax = segments[s * 4]
        val ay = segments[s * 4 + 1]
        val bx = segments[s * 4 + 2]
        val by = segments[s * 4 + 3]
        var dx = bx - ax
        var dy = by - ay
        val length = sqrt(dx * dx + dy * dy)
        if (length > 0f) {
            dx /= length
            dy /= length
        }

        // Extended along the line by half its width so neighbouring segments meet at the corners.
        val h = width * 0.5f
        val sx = ax - dx * h
        val sy = ay - dy * h
        val ex = bx + dx * h
        val ey = by + dy * h
        val nx = -dy * h
        val ny = dx * h
        var v = first
        v = outlineVertex(v, sx + nx, sy + ny, colour)
        v = outlineVertex(v, ex + nx, ey + ny, colour)
        v = outlineVertex(v, ex - nx, ey - ny, colour)
        return outlineVertex(v, sx - nx, sy - ny, colour)
    }

    private fun outlineVertex(v: Int, x: Float, y: Float, colour: Int): Int {
        outlinePositions[v * 2] = x
        outlinePositions[v * 2 + 1] = y
        outlineColors[v] = colour
        return v + 1
    }

    private companion object {
        const val TAU = (PI * 2.0).toFloat()
        const val TURN_PER_PX = 0.01f
        const val MAX_PITCH = 1.3f
        const val START_PITCH = 0.2f
        const val START_YAW = 0.35f
        const val ZOOM_STEP = 1.1f
        const val MIN_ZOOM = 0.5f
        const val MAX_ZOOM = 6f

        // A slow walk that surges and sways, in body pixels per second. Whole cycles, so the loop has no seam.
        const val WALK_SPEED = 25f
        const val WALK_SURGE = 25f
        const val WALK_SIDE = 15f
        const val SPRINT_SPEED = 90f
        const val SPRINT_SURGE = 20f
        const val SPRINT_SIDE = 10f
        const val SWAY_PERIOD = 12f
        const val SURGES = 3f
        const val SIDE_SWINGS = 2f
        const val WIND_STRENGTH = 3f

        // Limb swing in radians and stride phase per second.
        const val WALK_SWING = 0.45f
        const val SPRINT_SWING = 0.8f
        const val WALK_STRIDE = 6f
        const val SPRINT_STRIDE = 9f
        const val SWING_EASE = 4f
        const val SWING_REST = 1e-3f

        // Four seconds from rest is long enough for every feel preset to hang still.
        const val SETTLE_CALLS = 30
        const val SETTLE_DT = Cloth.STEP * Cloth.MAX_STEPS_PER_CALL

        // The default view frames the cape with a little room round it, in model pixels.
        const val VIEW_SIZE = 36f

        // Spread wings reach 26 pixels to either side.
        const val FLY_VIEW_SIZE = 58f
        const val MAX_PAN = 40f
        const val TARGET_Y = 8f
        const val TARGET_Z = 2.5f

        const val NOTHING = -1
        const val MIN_AREA = 1e-6f
        const val MIN_SEGMENT = 1e-4f
        const val INITIAL_SEGMENTS = 64

        const val LINE_WIDTH = 1.25f
        const val SHADOW_WIDTH = 3f
        const val HOVER = 0xFFFFFFFF.toInt()
        const val SHADOW = 0xB0000000.toInt()
    }
}
