package dev.deftu.bettercloaks.core.physics

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Body space: model pixels, x across, y down, z out of the back. The top row is pinned.
class Cloth(val cols: Int, val rows: Int) {
    init {
        require(cols >= 2 && rows >= 2) { "Cloth needs at least 2 × 2 points, got $cols × $rows" }
    }

    val count = cols * rows

    internal val pos = FloatArray(count * 3)
    internal val prev = FloatArray(count * 3)
    val render = FloatArray(count * 3)

    var anchorZ = 0f
        private set

    private val spacingX = WIDTH / (cols - 1)
    private val spacingY = HEIGHT / (rows - 1)
    private val normals = FloatArray(count * 3)

    // Extra share of the air each column catches when billowing: positive in the middle, negative at the edges, 0 overall.
    private val billowShare = FloatArray(cols)

    private val constraintA: IntArray
    private val constraintB: IntArray
    private val restLength: FloatArray
    private val constraintKind: ByteArray

    private var accumulator = 0f
    private var wavePhase = 0.0
    private var bodyVx = 0f
    private var bodyVy = 0f
    private var bodyVz = 0f
    private var bodyYawRate = 0f

    // Motion since the last velocity reading: sideways, down, back, yaw.
    private val travelled = FloatArray(4)
    private var travelTime = 0f

    // From 0, held at level, to 1, free to rise to the feel's own limit.
    private var lifted = 0f
    private var limitedFeel: Feel? = null
    private var limitedLift = 0f
    private val liftLimit = FloatArray(rows)
    private val liftCos = FloatArray(rows)
    private val liftSin = FloatArray(rows)
    private val head = HeadShape()

    init {
        for (i in 0 until cols) {
            val across = 2f * i / (cols - 1) - 1f
            billowShare[i] = 1f - across * across
        }

        val mean = billowShare.average().toFloat()
        for (i in 0 until cols) billowShare[i] = (billowShare[i] - mean) * BILLOW_GAIN

        val a = ArrayList<Int>()
        val b = ArrayList<Int>()
        val kinds = ArrayList<Byte>()
        fun link(i0: Int, j0: Int, i1: Int, j1: Int, kind: Byte) {
            if (i1 !in 0 until cols || j1 !in 0 until rows) return
            a += index(i0, j0)
            b += index(i1, j1)
            kinds += kind
        }

        for (j in 0 until rows) {
            for (i in 0 until cols) {
                link(i, j, i + 1, j, STRUCTURAL)
                link(i, j, i, j + 1, STRUCTURAL)
                link(i, j, i + 1, j + 1, SHEAR)
                link(i + 1, j, i, j + 1, SHEAR)
                link(i, j, i + 2, j, BEND_ACROSS)
                link(i, j, i, j + 2, BEND)
            }
        }

        constraintA = a.toIntArray()
        constraintB = b.toIntArray()
        constraintKind = kinds.toByteArray()
        restLength = FloatArray(constraintA.size) { c ->
            val dx = (constraintA[c] % cols - constraintB[c] % cols) * spacingX
            val dy = (constraintA[c] / cols - constraintB[c] / cols) * spacingY
            sqrt(dx * dx + dy * dy)
        }
    }

    fun index(col: Int, row: Int) = row * cols + col

    fun anchorX(col: Int) = WIDTH * 0.5f - col * spacingX

    fun reset(inputs: ClothInputs, style: CapeStyle) {
        anchorZ = anchorZ(inputs, style)
        for (j in 0 until rows) {
            for (i in 0 until cols) {
                val p = index(i, j) * 3
                pos[p] = anchorX(i)
                pos[p + 1] = j * spacingY
                pos[p + 2] = anchorZ
            }
        }

        pos.copyInto(prev)
        pos.copyInto(render)
        accumulator = 0f
        lifted = 0f
        forgetTravel()
        bodyVx = 0f
        bodyVy = 0f
        bodyVz = 0f
        bodyYawRate = 0f
    }

    /** Takes over the shape and motion of [other], which may have another number of points. */
    fun copyFrom(other: Cloth) {
        resample(other.pos, pos, other)
        resample(other.prev, prev, other)
        resample(other.render, render, other)
        anchorZ = other.anchorZ
        accumulator = other.accumulator
        lifted = other.lifted
        forgetTravel()
        wavePhase = other.wavePhase
        bodyVx = other.bodyVx
        bodyVy = other.bodyVy
        bodyVz = other.bodyVz
        bodyYawRate = other.bodyYawRate
    }

    private fun resample(from: FloatArray, to: FloatArray, other: Cloth) {
        for (j in 0 until rows) {
            val v = j * (other.rows - 1f) / (rows - 1)
            val j0 = min(v.toInt(), other.rows - 2)
            for (i in 0 until cols) {
                val u = i * (other.cols - 1f) / (cols - 1)
                val i0 = min(u.toInt(), other.cols - 2)
                for (axis in 0 until 3) {
                    val a = other.index(i0, j0) * 3 + axis
                    val b = other.index(i0, j0 + 1) * 3 + axis
                    val top = from[a] + (from[a + 3] - from[a]) * (u - i0)
                    val bottom = from[b] + (from[b + 3] - from[b]) * (u - i0)
                    to[index(i, j) * 3 + axis] = top + (bottom - top) * (v - j0)
                }
            }
        }
    }

    private fun anchorZ(inputs: ClothInputs, style: CapeStyle) = inputs.backZ + standOff(style, style.gap)

    // A thin cape moves out until its outside clears the skin's outer layer. A thicker one covers the layer anyway.
    private fun standOff(style: CapeStyle, gap: Float) = max(style.thickness * 0.5f + gap, LAYER_DEPTH - style.thickness * 0.5f) + CONTACT_GAP

    // Yaw in radians, movement in body-space pixels over dt seconds.
    @Suppress("LongParameterList") // one frame of body motion, all plain floats on a hot path
    fun applyMotion(yawDelta: Float, dx: Float, dy: Float, dz: Float, dt: Float, style: CapeStyle) {
        if (dt <= 0f) return

        // The game moves a wearer in steps of a millisecond, so frames shorter than that see none of it, then a spike.
        travelled[0] += dx
        travelled[1] += dy
        travelled[2] += dz
        travelled[3] += yawDelta
        travelTime += dt
        if (travelTime < MIN_TRAVEL_TIME) return

        val time = travelTime
        val feel = style.feel
        var vx = travelled[0] / time * feel.sideResponse
        var vy = travelled[1] / time * feel.verticalResponse
        var vz = travelled[2] / time * feel.forwardResponse
        val yawRate = travelled[3] / time * feel.turnResponse
        forgetTravel()
        val speed = sqrt(vx * vx + vy * vy + vz * vz)
        if (speed > MAX_TRAIL_SPEED) {
            val f = MAX_TRAIL_SPEED / speed
            vx *= f
            vy *= f
            vz *= f
        }

        // Positions arrive per frame and per tick, so the raw velocity jitters; ease towards it.
        val ease = time / (time + VELOCITY_SMOOTHING)
        bodyVx += (vx - bodyVx) * ease
        bodyVy += (vy - bodyVy) * ease
        bodyVz += (vz - bodyVz) * ease
        bodyYawRate += (yawRate - bodyYawRate) * ease
    }

    private fun forgetTravel() {
        travelled.fill(0f)
        travelTime = 0f
    }

    fun advance(dt: Float, style: CapeStyle, inputs: ClothInputs): Int {
        anchorZ = anchorZ(inputs, style)
        accumulator += dt
        var steps = 0
        while (accumulator >= STEP - STEP_EPSILON && steps < MAX_STEPS_PER_CALL) {
            step(style, inputs)
            accumulator -= STEP
            steps++
        }

        if (steps == MAX_STEPS_PER_CALL && accumulator >= STEP) accumulator = 0f
        interpolate(maxOf(accumulator, 0f) / STEP)
        return steps
    }

    private fun wet(factor: Float, submersion: Float) = 1f + (factor - 1f) * submersion

    private fun step(style: CapeStyle, inputs: ClothInputs) {
        val feel = style.feel
        val water = inputs.submersion
        wavePhase = (wavePhase + STEP * feel.waveSpeed * wet(WATER_WAVE_SPEED, water)) % 1.0
        if (feel.turnLag > 0f) lagBehindTurn(-bodyYawRate * feel.turnLag * STEP)
        pinTopRow()
        limitLift(feel)
        head.turnTo(inputs.headYaw, inputs.headPitch)

        val h2 = STEP * STEP
        val gravity = feel.gravity * wet(WATER_WEIGHT, water)
        val gy = inputs.gravityY * style.tiltCos - inputs.gravityZ * style.tiltSin
        val gz = inputs.gravityY * style.tiltSin + inputs.gravityZ * style.tiltCos
        val ax = (inputs.gravityX * gravity + inputs.windX * feel.windResponse) * h2
        val ay = (gy * gravity + inputs.windY * feel.windResponse) * h2
        val az = (gz * gravity + inputs.windZ * feel.windResponse) * h2
        val phase = wavePhase.toFloat() * TAU
        val waveK = if (feel.waveLength > 0f) TAU / feel.waveLength else 0f
        val waving = feel.waveAmplitude != 0f
        val keep = feel.keep * wet(WATER_KEEP, water)
        val evenDrag = (1f - feel.follow) * DRAG * wet(WATER_DRAG, water) * h2
        val gust = inputs.windZ * feel.windResponse * feel.billow * h2
        val edge = feel.edgeDrag
        val invStep = 1f / STEP
        // The lagging share of a turn already shows as the points' own motion.
        val yawRate = bodyYawRate * (1f - feel.turnLag)
        if (evenDrag > 0f) computeNormals()

        for (j in 1 until rows) {
            var wz = 0f
            var wx = 0f
            if (waving) {
                val along = phase - j * spacingY * waveK
                wz = feel.waveAmplitude * sin(along) * h2
                wx = feel.waveAmplitude * feel.sideWave * sin(along * 0.5f + SIDE_WAVE_OFFSET) * h2
            }

            for (i in 0 until cols) {
                val p = index(i, j) * 3
                val x = pos[p]
                val y = pos[p + 1]
                val z = pos[p + 2]
                val drag = evenDrag * (1f + feel.billow * billowShare[i])
                var dragX = 0f
                var dragY = 0f
                var dragZ = 0f
                if (drag > 0f) {
                    // Air seen from the body: the wearer's own motion and turn, minus the point's velocity.
                    val rx = -bodyVx - yawRate * z - (x - prev[p]) * invStep
                    val ry = -bodyVy - (y - prev[p + 1]) * invStep
                    val rz = -bodyVz + yawRate * x - (z - prev[p + 2]) * invStep
                    val nx = normals[p]
                    val ny = normals[p + 1]
                    val nz = normals[p + 2]
                    val into = rx * nx + ry * ny + rz * nz
                    dragX = (nx * into + (rx - nx * into) * edge) * drag
                    dragY = (ny * into + (ry - ny * into) * edge) * drag
                    dragZ = (nz * into + (rz - nz * into) * edge) * drag
                }

                pos[p] = x + (x - prev[p]) * keep + ax + wx + dragX
                pos[p + 1] = y + (y - prev[p + 1]) * keep + ay + dragY
                pos[p + 2] = z + (z - prev[p + 2]) * keep + az + gust * billowShare[i] + wz + dragZ
                prev[p] = x
                prev[p + 1] = y
                prev[p + 2] = z
            }
        }

        repeat(feel.iterations) {
            solveConstraints(feel)
            if (style.model == MotionModel.CHAIN) levelRows() else limitTwist(feel)
            collide(inputs, style)
        }

        limitStretch(pos, MAX_STRETCH)
    }

    // Only a real fall lifts the cape past level, so a jump never throws it over the shoulders. The top rows stop
    // earlier than the hem, which leaves a curve where one limit for all of them would leave a flat board.
    private fun limitLift(feel: Feel) {
        val falling = ((bodyVy - FALL_START) / (FALL_FULL - FALL_START)).coerceIn(0f, 1f)
        lifted = if (feel.maxSwing > LEVEL) max(falling, lifted - LIFT_RELEASE * STEP) else 0f
        if (feel === limitedFeel && lifted == limitedLift) return

        limitedFeel = feel
        limitedLift = lifted
        val level = min(feel.maxSwing, LEVEL)
        val hem = level + (feel.maxSwing - level) * lifted
        val curl = LIFT_CURL * (1f - feel.stiffness) * lifted
        for (j in 0 until rows) {
            val limit = (hem - curl * (1f - j / (rows - 1f))) * DEG_TO_RAD
            liftLimit[j] = limit
            liftCos[j] = cos(limit)
            liftSin[j] = sin(limit)
        }
    }

    // Turns the cape back about the wearer's own axis, which leaves it where it was in the world.
    private fun lagBehindTurn(angle: Float) {
        val c = cos(angle)
        val s = sin(angle)
        turn(pos, c, s)
        turn(prev, c, s)
    }

    private fun turn(points: FloatArray, c: Float, s: Float) {
        for (k in cols until count) {
            val p = k * 3
            val x = points[p]
            val z = points[p + 2]
            points[p] = x * c + z * s
            points[p + 2] = z * c - x * s
        }
    }

    private fun pinTopRow() {
        for (i in 0 until cols) {
            val p = i * 3
            pos[p] = anchorX(i)
            pos[p + 1] = 0f
            pos[p + 2] = anchorZ
            prev[p] = pos[p]
            prev[p + 1] = 0f
            prev[p + 2] = anchorZ
        }
    }

    private fun solveConstraints(feel: Feel) {
        for (c in constraintA.indices) {
            val stiffness = when (constraintKind[c]) {
                STRUCTURAL -> 1f
                SHEAR -> feel.shear
                BEND_ACROSS -> feel.stiffnessAcross
                else -> feel.stiffness
            }

            if (stiffness <= 0f) continue

            val ka = constraintA[c]
            val kb = constraintB[c]
            val wa = if (ka < cols) 0f else 1f
            val wb = if (kb < cols) 0f else 1f
            val w = wa + wb
            if (w == 0f) continue

            val pa = ka * 3
            val pb = kb * 3
            val dx = pos[pb] - pos[pa]
            val dy = pos[pb + 1] - pos[pa + 1]
            val dz = pos[pb + 2] - pos[pa + 2]
            val len = sqrt(dx * dx + dy * dy + dz * dz)
            if (len < MIN_LENGTH) continue

            val f = (len - restLength[c]) / len * stiffness / w
            pos[pa] += dx * f * wa
            pos[pa + 1] += dy * f * wa
            pos[pa + 2] += dz * f * wa
            pos[pb] -= dx * f * wb
            pos[pb + 1] -= dy * f * wb
            pos[pb + 2] -= dz * f * wb
        }
    }

    private fun levelRows() {
        for (j in 1 until rows) {
            var cx = 0f
            var cy = 0f
            var cz = 0f
            for (i in 0 until cols) {
                val p = index(i, j) * 3
                cx += pos[p]
                cy += pos[p + 1]
                cz += pos[p + 2]
            }

            cx /= cols
            cy /= cols
            cz /= cols
            for (i in 0 until cols) {
                val p = index(i, j) * 3
                pos[p] = cx + anchorX(i)
                pos[p + 1] = cy
                pos[p + 2] = cz
            }
        }
    }

    // Turns any row that has twisted past the limit back to it, about its own centre.
    private fun limitTwist(feel: Feel) {
        for (j in 1 until rows) {
            val l = index(0, j) * 3
            val r = index(cols - 1, j) * 3
            val across = pos[l] - pos[r]
            val depth = pos[r + 2] - pos[l + 2]
            val twist = atan2(depth, across)
            if (abs(twist) <= feel.twistRad) continue

            val turn = (if (twist > 0f) feel.twistRad else -feel.twistRad) - twist
            val c = cos(turn)
            val s = sin(turn)
            var cx = 0f
            var cz = 0f
            for (i in 0 until cols) {
                val p = index(i, j) * 3
                cx += pos[p]
                cz += pos[p + 2]
            }

            cx /= cols
            cz /= cols
            for (i in 0 until cols) {
                val p = index(i, j) * 3
                val ox = pos[p] - cx
                val oz = pos[p + 2] - cz
                pos[p] = cx + ox * c + oz * s
                pos[p + 2] = cz - ox * s + oz * c
            }
        }
    }

    private fun collide(inputs: ClothInputs, style: CapeStyle) {
        val feel = style.feel
        val back = inputs.backZ + standOff(style, 0f)
        val clear = style.thickness * 0.5f + CONTACT_GAP
        // Past level "down" turns negative, so the sideways limit is taken along the cape instead.
        val along = max(lifted, feel.billow)
        for (k in cols until count) {
            val p = k * 3
            if (pos[p + 1] > inputs.floorY) pos[p + 1] = inputs.floorY
            val y = pos[p + 1]
            val limit = when {
                y > inputs.legPivotY -> back + (y - inputs.legPivotY) * inputs.legSlope
                y < 0f -> max(back, min(back - y * HEAD_RAMP, head.back(pos[p], -y) + clear))
                else -> back
            }

            if (pos[p + 2] < limit) pos[p + 2] = limit

            val col = k % cols
            val row = k / cols
            val dy = pos[p + 1]
            val dz = pos[p + 2] - anchorZ
            // The middle may rise a little further than the edges, or a billowing cape would go flat at its limit.
            val further = feel.billow * billowShare[col] * LIMIT_BILLOW
            if (atan2(dz, dy) > liftLimit[row] + further) {
                val r = sqrt(dy * dy + dz * dz)
                pos[p + 1] = r * (liftCos[row] - further * liftSin[row])
                pos[p + 2] = anchorZ + r * (liftSin[row] + further * liftCos[row])
            }

            val dx = pos[p] - anchorX(col)
            val down = pos[p + 1]
            if (along > 0f) {
                val out = (pos[p + 2] - anchorZ) * along
                val reach = sqrt(down * down + out * out) * feel.sideTan
                pos[p] = anchorX(col) + dx.coerceIn(-reach, reach)
            } else if (abs(atan2(dx, down)) > feel.sideRad) {
                val r = sqrt(dx * dx + down * down)
                pos[p] = anchorX(col) + if (dx < 0f) -r * feel.sideSin else r * feel.sideSin
                pos[p + 1] = r * feel.sideCos
            }
        }
    }

    private fun computeNormals() {
        for (j in 0 until rows) {
            val up = maxOf(j - 1, 0) * cols
            val down = minOf(j + 1, rows - 1) * cols
            for (i in 0 until cols) {
                val l = (j * cols + maxOf(i - 1, 0)) * 3
                val r = (j * cols + minOf(i + 1, cols - 1)) * 3
                val u = (up + i) * 3
                val d = (down + i) * 3
                val ux = pos[r] - pos[l]
                val uy = pos[r + 1] - pos[l + 1]
                val uz = pos[r + 2] - pos[l + 2]
                val vx = pos[d] - pos[u]
                val vy = pos[d + 1] - pos[u + 1]
                val vz = pos[d + 2] - pos[u + 2]
                var nx = vy * uz - vz * uy
                var ny = vz * ux - vx * uz
                var nz = vx * uy - vy * ux
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                if (len > MIN_LENGTH) {
                    nx /= len
                    ny /= len
                    nz /= len
                } else {
                    nx = 0f
                    ny = 0f
                    nz = 1f
                }

                val p = (j * cols + i) * 3
                normals[p] = nx
                normals[p + 1] = ny
                normals[p + 2] = nz
            }
        }
    }

    private fun limitStretch(buf: FloatArray, stretch: Float) {
        val maxLength = spacingY * stretch
        for (k in cols until count) {
            val p = k * 3
            val q = (k - cols) * 3
            val dx = buf[p] - buf[q]
            val dy = buf[p + 1] - buf[q + 1]
            val dz = buf[p + 2] - buf[q + 2]
            val len = sqrt(dx * dx + dy * dy + dz * dz)
            if (len <= maxLength) continue

            val f = maxLength / len
            buf[p] = buf[q] + dx * f
            buf[p + 1] = buf[q + 1] + dy * f
            buf[p + 2] = buf[q + 2] + dz * f
        }
    }

    private fun interpolate(alpha: Float) {
        val a = min(alpha, 1f)
        for (p in render.indices) {
            render[p] = prev[p] + (pos[p] - prev[p]) * a
        }
    }

    companion object {
        const val STEP = 1f / 60f
        const val MAX_STEPS_PER_CALL = 8
        const val WIDTH = 10f
        const val HEIGHT = 16f

        // Frame times summed in float land just short of a step; without slack a step slips a frame.
        private const val STEP_EPSILON = 1e-6f

        // Solver iterations can't undo a violent jerk, so links are capped top-down after each step.
        private const val MAX_STRETCH = 1.1f

        // Faster than this (px/s, about 15 blocks/s) only adds jitter, never more lift.
        private const val MAX_TRAIL_SPEED = 240f

        // Air drag per second at follow 0: sprinting (90 px/s) against 320 px/s² gravity lifts a cape about 55°.
        private const val DRAG = 5.5f
        private const val VELOCITY_SMOOTHING = 0.08f
        private const val MIN_TRAVEL_TIME = 0.004f

        // Water: the cape floats more, moves through thicker drag, settles faster and ripples slower.
        private const val WATER_WEIGHT = 0.35f
        private const val WATER_DRAG = 3f
        private const val WATER_KEEP = 0.9f
        private const val WATER_WAVE_SPEED = 1f / 3f

        // Keeps the inside face just off the body so the two never z-fight where they touch.
        private const val CONTACT_GAP = 0.02f

        // Strong enough that, at full billow and High detail, the side edges catch almost no air.
        private const val BILLOW_GAIN = 1.8f

        // Radians of extra lift per unit of billow share.
        private const val LIMIT_BILLOW = 0.12f

        // Pixels back per pixel up, from the shoulders to the back of the head.
        private const val HEAD_RAMP = 1.5f

        // How far the outside of a cape has to stand off the body to clear a 3D jacket and arms at rest.
        private const val LAYER_DEPTH = 0.6f

        // A cape lifted this many degrees lies level with the shoulders.
        private const val LEVEL = 90f

        // Falling speeds in px/s: just over what a jump lands at, and a fall of about three blocks.
        private const val FALL_START = 150f
        private const val FALL_FULL = 225f

        // Share of the extra lift lost per second after a fall.
        private const val LIFT_RELEASE = 2.5f

        // Degrees the top row stops short of the hem, for the softest cloth.
        private const val LIFT_CURL = 50f

        private const val MIN_LENGTH = 1e-6f
        private const val TAU = (Math.PI * 2.0).toFloat()
        private const val SIDE_WAVE_OFFSET = 1.3f

        private const val STRUCTURAL: Byte = 0
        private const val SHEAR: Byte = 1
        private const val BEND: Byte = 2
        private const val BEND_ACROSS: Byte = 3
    }
}
