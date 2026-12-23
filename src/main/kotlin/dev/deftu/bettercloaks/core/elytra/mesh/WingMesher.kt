package dev.deftu.bettercloaks.core.elytra.mesh

import dev.deftu.bettercloaks.core.elytra.WingLook
import dev.deftu.bettercloaks.core.elytra.WingPose
import dev.deftu.bettercloaks.core.elytra.WingSide
import dev.deftu.bettercloaks.core.elytra.WingStyle
import dev.deftu.bettercloaks.core.mesh.CapeVertexSink
import dev.deftu.bettercloaks.core.mesh.QuadBuilder

// Draws in the wing's own ModelPart space, in model pixels. Reuses buffers between calls, so one instance must stay on one thread.
class WingMesher {
    private val quad = QuadBuilder()
    private val strips = StripWing(quad)
    private val voxels = VoxelWing(quad)

    fun emit(side: WingSide, pose: WingPose, style: WingStyle, fine: Boolean, sink: CapeVertexSink) {
        val flex = pose.of(side).flex
        quad.sink = sink
        when {
            // Far away the detailed looks cost too much for what they show.
            !fine -> strips.smooth(side, flex, style.thickness)
            style.look == WingLook.FEATHERED -> strips.feathered(side, flex, pose.open, style.thickness)
            style.look == WingLook.VOXEL -> voxels.emit(side, flex, style.thickness)
            else -> strips.smooth(side, flex, style.thickness)
        }

        quad.sink = null
    }
}
