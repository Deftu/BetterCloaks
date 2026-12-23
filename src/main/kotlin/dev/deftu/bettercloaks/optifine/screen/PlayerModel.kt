package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.deftu.bettercloaks.core.source.CapeImage
import dev.deftu.bettercloaks.editor.FrameClock
import dev.deftu.bettercloaks.editor.PreviewMotion
import dev.deftu.bettercloaks.editor.PreviewScene
import dev.deftu.bettercloaks.editor.PreviewSource
import dev.deftu.bettercloaks.editor.PreviewWear
import dev.deftu.bettercloaks.editor.view.LocalSkin
import dev.deftu.bettercloaks.editor.view.SkinPixels

/** The player on the OptiFine screen, bare until the first design has loaded. */
class PlayerModel : PreviewSource {
    val scene = PreviewScene()

    /** The last frame time, in nanoseconds. Views that read it in their draw redraw every frame. */
    val frame = mutableLongStateOf(0L)

    var wear by mutableStateOf(PreviewWear.CAPE)
        private set
    var motion by mutableStateOf(PreviewMotion.WALK)
        private set

    override var shown = IntArray(CapeImage.BASE_WIDTH * CapeImage.BASE_WIDTH / 2)
        private set
    override var shownVersion = 0
        private set
    override val skin: SkinPixels? get() = skinLoad.getNow(null)

    private val skinLoad = LocalSkin.loadAsync()
    private val clock = FrameClock()
    private var width = CapeImage.BASE_WIDTH

    init {
        scene.motion = motion
    }

    fun show(cape: CapeImage) {
        shown = cape.frames[0]
        width = cape.width
        shownVersion++
    }

    fun selectWear(value: PreviewWear) {
        wear = value
        scene.wear = value
        selectMotion(value.orStill(motion))
    }

    fun selectMotion(value: PreviewMotion) {
        motion = value
        scene.motion = value
    }

    fun onFrame(now: Long) {
        scene.queue(clock.tick(now))
        scene.show(shown, width)
        scene.skin = skin
        frame.longValue = now
    }
}
