package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.core.editor.CapeDocument
import dev.deftu.bettercloaks.core.editor.CapeFace
import dev.deftu.bettercloaks.editor.view.LocalSkin
import dev.deftu.bettercloaks.editor.view.SkinPixels
import java.util.IdentityHashMap
import java.util.concurrent.CompletableFuture

/**
 * What the editor draws: the bitmap of the frame being edited, the frame the 3D view shows and a
 * thumbnail per frame. The edited frame is filled (and so uploaded) as soon as it changes, so
 * painting shows at once; thumbnails wait for a UI frame with no other fill and no stroke in progress.
 */
class EditorTextures {
    val canvas = CapeBitmap(MIN_WIDTH)
    private val skinLoad = CompletableFuture.supplyAsync(LocalSkin::load).exceptionally { SkinPixels.blank() }
    private val thumbnails = IdentityHashMap<IntArray, CapeBitmap>()
    private var known = arrayOfNulls<IntArray>(0)

    private var revision = -1
    private var playMillis = 0.0

    /** The frame the 3D view shows: the edited one, or the playing one while [animate] is on. */
    var shown: IntArray? = null
        private set

    /** Moves whenever [shown] changes or its pixels may have. */
    var shownVersion = 0
        private set

    /** The local player's skin, once it has loaded. */
    val skin: SkinPixels? get() = skinLoad.getNow(null)

    /** Plays the animation in the 3D view; otherwise it shows the frame being edited. */
    var animate = false

    private var fills = 0

    /** Moves when frames are added, removed, moved or replaced. */
    var structure = 0
        private set

    fun thumbnail(frame: IntArray): CapeBitmap? = thumbnails[frame]

    fun update(document: CapeDocument, stroking: Boolean, dt: Float) {
        fills = 0
        val current = document.frame()
        if (document.revision != revision) {
            revision = document.revision
            canvas.fill(current, document.width, 0, 0, document.width, document.height)
            fills++
            shownVersion++
            syncThumbnails(document)
            thumbnails[current]?.stale = true
            for (frame in document.repainted) thumbnails[frame]?.stale = true
            document.repainted.clear()
        }

        val next = if (animate) {
            playMillis = (playMillis + dt * MILLIS) % (document.frameMillis.toDouble() * document.frameCount)
            document.frame((playMillis / document.frameMillis).toInt().coerceIn(0, document.frameCount - 1))
        } else {
            current
        }

        if (next !== shown) {
            shown = next
            shownVersion++
        }

        if (fills == 0 && !stroking) fillThumbnail(document)
    }

    private fun fillThumbnail(document: CapeDocument) {
        val front = document.layout.rect(CapeFace.FRONT)
        for (i in 0 until document.frameCount) {
            val frame = document.frame(i)
            val thumbnail = thumbnails[frame] ?: continue
            if (!thumbnail.stale) continue
            thumbnail.fill(frame, document.width, front.x, front.y, front.width, front.height)
            fills++
            return
        }
    }

    // Frames are only added, removed or replaced along with a revision change.
    private fun syncThumbnails(document: CapeDocument) {
        val count = document.frameCount
        var same = known.size == count
        for (i in 0 until count) {
            if (!same) break
            same = known[i] === document.frame(i)
        }

        if (same) return
        structure++
        known = arrayOfNulls(count)
        for (i in 0 until count) known[i] = document.frame(i)
        thumbnails.keys.retainAll { key -> known.any { it === key } }
        for (i in 0 until count) {
            val frame = document.frame(i)
            if (frame !in thumbnails) thumbnails[frame] = CapeBitmap(1)
        }
    }

    private companion object {
        const val MIN_WIDTH = 512
        const val MILLIS = 1000.0
    }
}
