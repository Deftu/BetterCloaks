package dev.deftu.bettercloaks.render

import dev.deftu.bettercloaks.core.mesh.CapeMesher
import dev.deftu.bettercloaks.core.mesh.CapeVertexSink
import dev.deftu.bettercloaks.core.physics.CapeStyle
import dev.deftu.bettercloaks.core.physics.Cloth

class CapeGeometry(var cloth: Cloth, var style: CapeStyle) {
    var light = 0
    var fine = true
    var glint = false
    var translucent = false
    var handle: Any? = null
    //? if >=1.21 {
    val translucentType = TranslucentType()
    //?}

    fun emit(sink: CapeVertexSink) {
        MESHER.emit(style.look, cloth, style.thickness, style.snapStep, fine, sink)
    }

    private companion object {
        // Only used on the render thread.
        val MESHER = CapeMesher()
    }
}
