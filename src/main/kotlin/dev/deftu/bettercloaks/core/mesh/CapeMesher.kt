package dev.deftu.bettercloaks.core.mesh

import dev.deftu.bettercloaks.core.physics.CapeLook
import dev.deftu.bettercloaks.core.physics.Cloth
import kotlin.math.round

// Reuses buffers between calls, so one instance must stay on one thread.
class CapeMesher {
    private val quad = QuadBuilder()
    private val smooth = SmoothMesh(quad)
    private val texels = TexelGrid()
    private val blocky = BlockyMesh(quad, texels)
    private val voxels = VoxelMesh(quad, texels)

    fun emit(
        look: CapeLook,
        cloth: Cloth,
        thickness: Float,
        snapStep: Float,
        fine: Boolean,
        sink: CapeVertexSink,
    ) {
        quad.sink = sink
        val half = thickness * 0.5f
        if (look == CapeLook.SMOOTH) {
            smooth.emit(cloth.render, cloth.cols, cloth.rows, half)
        } else {
            texels.resample(cloth.render, cloth.cols, cloth.rows)
            when {
                look == CapeLook.BLOCKY -> blocky.emit(half, 0f, cloth.anchorZ)
                // Far away a voxel cape costs too much for what it shows; snapped rows read the same.
                look == CapeLook.PIXEL || !fine -> blocky.emit(half, snapStep, cloth.anchorZ)
                else -> voxels.emit(snapStep, half, cloth.anchorZ)
            }
        }

        quad.sink = null
    }

    companion object {
        const val TEXELS_ACROSS = 10
        const val TEXELS_DOWN = 16
    }
}

internal fun snapTo(value: Float, rest: Float, step: Float) = if (step <= 0f) value else rest + round((value - rest) / step) * step
