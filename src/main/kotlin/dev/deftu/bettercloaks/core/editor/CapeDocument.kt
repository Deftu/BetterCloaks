package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.local.LocalCape
import dev.deftu.bettercloaks.core.source.CapeImage
import kotlin.math.roundToInt

/**
 * A local cape being edited. Not thread-safe. [resize] and [importLayout] clear the undo history;
 * everything else can be undone.
 *
 * [defaultElytra] is a whole texture whose elytra fills every frame that has none, so the elytra is
 * never invisible. It isn't saved: a cape without an elytra shows the game's own.
 */
class CapeDocument private constructor(width: Int, frames: List<IntArray>, frameMillis: Int, historyBytes: Int, private val defaultElytra: CapeImage?) {
    var width = width
        private set
    val height get() = width / 2

    var layout = CapeLayout(width)
        private set

    /** Moves on every visible change. */
    var revision = 0
        private set

    var currentFrame = 0
        private set

    var frameMillis = frameMillis
        set(value) {
            val millis = value.coerceAtLeast(LocalCape.MIN_FRAME_MILLIS)
            if (millis == field) return
            field = millis
            revision++
        }

    private val frames = ArrayList(frames)
    private val history = CapeHistory(historyBytes.toLong())
    private var edgeSources = layout.edgeSources()
    private var elytra = scaledElytra()

    init {
        this.frames.forEach(::prepare)
    }

    // Edit recording: touched[i] == stamp marks a pixel whose old value is already saved.
    private var touched = IntArray(width * height)
    private var stamp = 0
    private var editFrame: IntArray? = null
    private var editIndices = IntArray(INITIAL_EDIT)
    private var editBefore = IntArray(INITIAL_EDIT)
    private var editCount = 0

    /** Copies the front pixels onto the edge strips they meet, within each change's undo step. */
    var autoEdges = false
        set(value) {
            if (value == field) return
            field = value
            if (value) deriveAllEdges()
        }

    /** Frames whose pixels undo or redo changed since a view last looked, as several can change before it does. */
    internal val repainted = ArrayList<IntArray>()

    val frameCount get() = frames.size
    val maxFrames get() = LocalCape.maxFrames(width)
    val canUndo get() = history.canUndo
    val canRedo get() = history.canRedo
    internal val historyBytes get() = history.bytes

    /** The live pixels of a frame, row-major. Read them, but change them only through this class. */
    fun frame(index: Int = currentFrame): IntArray = frames[index]

    fun pixel(x: Int, y: Int): Int = frames[currentFrame][y * width + x]

    fun allEdgesMatchFront(): Boolean = frames.indices.all(::edgesMatchFront)

    fun edgesMatchFront(frame: Int = currentFrame): Boolean {
        val pixels = frames[frame]
        val pairs = edgeSources
        var k = 0
        while (k < pairs.size) {
            if (pixels[pairs[k]] != pixels[pairs[k + 1]]) return false
            k += 2
        }

        return true
    }

    fun selectFrame(index: Int) {
        val target = index.coerceIn(0, frames.size - 1)
        if (target == currentFrame) return
        finishEdit()
        currentFrame = target
        revision++
    }

    /** Inserts a frame with nothing on the cape after the current one and selects it. */
    fun addFrame(): Boolean = insertFrame(IntArray(width * height).also(::fillElytra))

    fun duplicateFrame(): Boolean = insertFrame(frames[currentFrame].copyOf())

    fun deleteFrame(index: Int = currentFrame): Boolean {
        if (frames.size <= 1 || index !in frames.indices) return false
        finishEdit()
        history.push(CapeHistory.FrameRemoved(index, frames[index]))
        removeAt(index)
        return true
    }

    /** Moves a frame so it ends up at [to], and selects it. */
    fun moveFrame(from: Int, to: Int): Boolean {
        if (from !in frames.indices || to !in frames.indices || from == to) return false
        finishEdit()
        history.push(CapeHistory.FrameMoved(from, to))
        move(from, to)
        return true
    }

    fun undo(): Boolean {
        finishEdit()
        when (val step = history.popUndo() ?: return false) {
            is CapeHistory.Pixels -> applyPixels(step, step.before)
            is CapeHistory.FrameAdded -> removeAt(step.index, step.index - 1)
            is CapeHistory.FrameRemoved -> insertAt(step.index, step.frame)
            is CapeHistory.FrameMoved -> move(step.to, step.from)
            is CapeHistory.FramesReplaced -> replaceFrames(step.before, step.millisBefore, step.index)
        }

        return true
    }

    fun redo(): Boolean {
        finishEdit()
        when (val step = history.popRedo() ?: return false) {
            is CapeHistory.Pixels -> applyPixels(step, step.after)
            is CapeHistory.FrameAdded -> insertAt(step.index, step.frame)
            is CapeHistory.FrameRemoved -> removeAt(step.index)
            is CapeHistory.FrameMoved -> move(step.from, step.to)
            is CapeHistory.FramesReplaced -> replaceFrames(step.after, step.millisAfter, 0)
        }

        return true
    }

    /**
     * Replaces every frame with an image that already has the cape layout: 2:1, or a vertical
     * strip of 2:1 frames. A supported width (64, 128, 256 or 512) becomes the document's
     * resolution; any other is scaled to the current one. Frames past [maxFrames] are dropped.
     * Returns false when the image isn't laid out that way ([isCapeLayout]).
     */
    fun importLayout(width: Int, height: Int, argb: IntArray): Boolean {
        if (!isCapeLayout(width, height) || argb.size != width * height) return false
        val frameHeight = width / 2

        val target = targetWidth(width)
        val count = minOf(height / frameHeight, LocalCape.maxFrames(target))
        val size = width * frameHeight
        val imported = List(count) { index ->
            val frame = IntArray(target * target / 2)
            if (target == width) {
                System.arraycopy(argb, index * size, frame, 0, size)
            } else {
                PixelScaling.nearest(argb.copyOfRange(index * size, (index + 1) * size), width, frameHeight, frame, target, target / 2)
            }
            frame
        }

        replaceAll(target, imported)
        return true
    }

    /**
     * Scales an image to fit inside the front face of the current frame, keeping its aspect
     * ratio, and centres it. Nearest-neighbour when enlarging keeps pixel art sharp; shrinking
     * averages. Pixels of the front outside the fitted image are left as they are. One undo step.
     */
    fun importFront(width: Int, height: Int, argb: IntArray): Boolean {
        if (width < 1 || height < 1 || argb.size != width * height) return false
        val at = frontRect(width, height)
        val fitted = fit(width, height, argb, at)
        beginEdit()
        for (y in 0 until at.height) {
            for (x in 0 until at.width) paint(at.x + x, at.y + y, fitted[y * at.width + x])
        }

        if (autoEdges) deriveEdges()
        if (editCount > 0) revision++
        finishEdit()
        return true
    }

    /**
     * Replaces the animation with [frames], each fitted onto the front of the current frame as
     * [importFront] does. Evenly drops frames past [maxFrames], keeping the speed. One undo step.
     */
    fun importAnimation(width: Int, height: Int, frames: List<IntArray>, millis: Int): Boolean {
        if (width < 1 || height < 1 || frames.isEmpty() || frames.any { it.size != width * height }) return false
        finishEdit()
        val at = frontRect(width, height)
        val base = this.frames[currentFrame]
        val count = minOf(frames.size, maxFrames)
        val imported = List(count) { index ->
            val frame = base.copyOf()
            val fitted = fit(width, height, frames[index * frames.size / count], at)
            for (y in 0 until at.height) System.arraycopy(fitted, y * at.width, frame, (at.y + y) * this.width + at.x, at.width)
            clean(frame)
            if (autoEdges) copyEdges(frame)
            frame
        }

        val time = (millis.toLong() * frames.size / count).toInt().coerceAtLeast(LocalCape.MIN_FRAME_MILLIS)
        history.push(CapeHistory.FramesReplaced(this.frames.toList(), imported, frameMillis, time, currentFrame))
        replaceFrames(imported, time, 0)
        return true
    }

    /** Replaces every frame with [frames], which are whole 2:1 cape textures. Clears the history, like [importLayout]. */
    fun importLayoutAnimation(width: Int, height: Int, frames: List<IntArray>, millis: Int): Boolean {
        if (width < 2 || height * 2 != width || frames.isEmpty() || frames.any { it.size != width * height }) return false
        val target = targetWidth(width)
        val count = minOf(frames.size, LocalCape.maxFrames(target))
        val imported = List(count) { index ->
            val source = frames[index * frames.size / count]
            if (target == width) source.copyOf() else IntArray(target * target / 2).also { PixelScaling.nearest(source, width, height, it, target, target / 2) }
        }

        replaceAll(target, imported)
        frameMillis = (millis.toLong() * frames.size / count).toInt()
        return true
    }

    private fun targetWidth(imported: Int): Int = when {
        imported in LocalCape.WIDTHS -> imported
        imported > LocalCape.WIDTHS.last() -> LocalCape.WIDTHS.last()
        else -> width
    }

    private fun frontRect(width: Int, height: Int): PixelRect {
        val front = layout.rect(CapeFace.FRONT)
        val scale = minOf(front.width.toDouble() / width, front.height.toDouble() / height)
        val fitWidth = (width * scale).roundToInt().coerceIn(1, front.width)
        val fitHeight = (height * scale).roundToInt().coerceIn(1, front.height)
        return PixelRect(front.x + (front.width - fitWidth) / 2, front.y + (front.height - fitHeight) / 2, fitWidth, fitHeight)
    }

    private fun fit(width: Int, height: Int, argb: IntArray, into: PixelRect): IntArray {
        val fitted = IntArray(into.width * into.height)
        if (into.width >= width && into.height >= height) {
            PixelScaling.nearest(argb, width, height, fitted, into.width, into.height)
        } else {
            PixelScaling.box(argb, width, height, fitted, into.width, into.height)
        }

        return fitted
    }

    /** Writes every pixel of [argb] with non-zero alpha into the current frame as one undo step. False on a size mismatch or when nothing changed. */
    fun applyOverlay(argb: IntArray): Boolean {
        if (argb.size != width * height) return false
        beginEdit()
        if (hasDefaultElytra(frames[currentFrame])) eachElytraPixel { frame, _ -> paintIndex(frame, 0) }
        for (i in argb.indices) {
            if (argb[i] ushr 24 != 0) paintIndex(i, argb[i])
        }

        if (autoEdges) deriveEdges()
        val changed = editCount > 0
        if (changed) revision++
        finishEdit()
        return changed
    }

    /** Scales every frame to [newWidth] with nearest-neighbour. False if the width is unsupported or the frames wouldn't fit. */
    fun resize(newWidth: Int): Boolean {
        if (newWidth !in LocalCape.WIDTHS || frames.size > LocalCape.maxFrames(newWidth)) return false
        if (newWidth == width) return true
        val resized = frames.map { frame ->
            IntArray(newWidth * newWidth / 2).also { PixelScaling.nearest(frame, width, height, it, newWidth, newWidth / 2) }
        }

        replaceAll(newWidth, resized)
        return true
    }

    /** A copy of the cape as it looks, default elytra included. */
    fun toLocalCape(): LocalCape = LocalCape(width, height, frames.map { it.copyOf() }, frameMillis)

    /** A copy of the cape in its saved form, without the elytra on frames that still have the default one. */
    fun toSavedCape(): LocalCape {
        val saved = frames.map { frame ->
            frame.copyOf().also { if (hasDefaultElytra(frame)) eachElytraPixel { index, _ -> it[index] = 0 } }
        }
        return LocalCape(width, height, saved, frameMillis)
    }

    private fun scaledElytra(): IntArray? {
        val source = defaultElytra ?: return null
        val rect = layout.rect(CapeFace.ELYTRA)
        val from = CapeLayout(source.width).rect(CapeFace.ELYTRA)
        val pixels = IntArray(from.width * from.height)
        for (y in 0 until from.height) System.arraycopy(source.frames[0], (from.y + y) * source.width + from.x, pixels, y * from.width, from.width)
        return fit(from.width, from.height, pixels, rect)
    }

    /** Calls [action] with each elytra pixel's index in a frame and in [elytra]. */
    private inline fun eachElytraPixel(action: (Int, Int) -> Unit) {
        val rect = layout.rect(CapeFace.ELYTRA)
        for (y in 0 until rect.height) {
            for (x in 0 until rect.width) action((rect.y + y) * width + rect.x + x, y * rect.width + x)
        }
    }

    private fun prepare(frame: IntArray) {
        clean(frame)
        fillElytra(frame)
    }

    // Clear pixels keep a colour in many files, which tools comparing pixels would trip over.
    private fun clean(frame: IntArray) {
        for (i in frame.indices) if (frame[i] ushr ALPHA_SHIFT == 0) frame[i] = 0
    }

    private fun fillElytra(frame: IntArray) {
        val pixels = elytra ?: return
        eachElytraPixel { index, _ -> if (frame[index] ushr ALPHA_SHIFT != 0) return }
        eachElytraPixel { index, source -> frame[index] = pixels[source] }
    }

    private fun hasDefaultElytra(frame: IntArray): Boolean {
        val pixels = elytra ?: return false
        eachElytraPixel { index, source -> if (frame[index] != pixels[source]) return false }
        return true
    }

    /** Starts recording one undo step on the current frame. Returns a token that stays valid until the step ends. */
    internal fun beginEdit(): Int {
        finishEdit()
        if (stamp == Int.MAX_VALUE) {
            touched.fill(0)
            stamp = 0
        }

        stamp++
        editFrame = frames[currentFrame]
        editCount = 0
        return stamp
    }

    /** The token of the step being recorded, or 0 when none is. */
    internal val editToken get() = if (editFrame != null) stamp else 0

    /** Sets a pixel inside the step being recorded; out-of-bounds pixels are ignored. True if it changed. */
    internal fun paint(x: Int, y: Int, colour: Int): Boolean {
        if (x < 0 || y < 0 || x >= width || y >= height) return false
        return paintIndex(y * width + x, colour)
    }

    private fun paintIndex(i: Int, wanted: Int): Boolean {
        val frame = editFrame ?: return false
        val colour = if (wanted ushr ALPHA_SHIFT == 0) 0 else wanted
        val old = frame[i]
        if (old == colour) return false
        if (touched[i] != stamp) {
            touched[i] = stamp
            if (editCount == editIndices.size) {
                editIndices = editIndices.copyOf(editCount * 2)
                editBefore = editBefore.copyOf(editCount * 2)
            }

            editIndices[editCount] = i
            editBefore[editCount] = old
            editCount++
        }

        frame[i] = colour
        return true
    }

    internal fun changed() {
        if (autoEdges) deriveEdges()
        revision++
    }

    /** Ends the step being recorded and adds it to the history if it changed anything. */
    internal fun finishEdit() {
        val frame = editFrame ?: return
        editFrame = null
        // Derived edges can put back a pixel's old value; those entries are not changes.
        var count = 0
        for (k in 0 until editCount) {
            if (frame[editIndices[k]] == editBefore[k]) continue
            editIndices[count] = editIndices[k]
            editBefore[count] = editBefore[k]
            count++
        }

        editCount = 0
        if (count == 0) return
        val indices = editIndices.copyOf(count)
        val after = IntArray(count) { frame[indices[it]] }
        history.push(CapeHistory.Pixels(frame, indices, editBefore.copyOf(count), after))
    }

    private fun deriveEdges() {
        val frame = editFrame ?: return
        val pairs = edgeSources
        var k = 0
        while (k < pairs.size) {
            paintIndex(pairs[k], frame[pairs[k + 1]])
            k += 2
        }
    }

    // One undo step for every frame it changes.
    private fun deriveAllEdges() {
        if (allEdgesMatchFront()) return
        finishEdit()
        val index = currentFrame
        val derived = frames.map { frame -> frame.copyOf().also(::copyEdges) }
        history.push(CapeHistory.FramesReplaced(frames.toList(), derived, frameMillis, frameMillis, index))
        replaceFrames(derived, frameMillis, index)
    }

    private fun copyEdges(frame: IntArray) {
        for (k in edgeSources.indices step 2) frame[edgeSources[k]] = frame[edgeSources[k + 1]]
    }

    private fun insertFrame(frame: IntArray): Boolean {
        if (frames.size >= maxFrames) return false
        finishEdit()
        val index = currentFrame + 1
        history.push(CapeHistory.FrameAdded(index, frame))
        insertAt(index, frame)
        return true
    }

    private fun insertAt(index: Int, frame: IntArray) {
        frames.add(index, frame)
        currentFrame = index
        revision++
    }

    private fun removeAt(index: Int, select: Int = index) {
        frames.removeAt(index)
        currentFrame = minOf(select, frames.size - 1)
        revision++
    }

    private fun move(from: Int, to: Int) {
        frames.add(to, frames.removeAt(from))
        currentFrame = to
        revision++
    }

    private fun replaceFrames(replacement: List<IntArray>, millis: Int, index: Int) {
        frames.clear()
        frames.addAll(replacement)
        currentFrame = index
        frameMillis = millis
        revision++
    }

    private fun applyPixels(step: CapeHistory.Pixels, values: IntArray) {
        for (k in step.indices.indices) step.frame[step.indices[k]] = values[k]
        if (repainted.none { it === step.frame }) repainted += step.frame
        val index = frames.indexOfFirst { it === step.frame }
        if (index >= 0) currentFrame = index
        revision++
    }

    private fun replaceAll(newWidth: Int, newFrames: List<IntArray>) {
        finishEdit()
        history.clear()
        frames.clear()
        frames.addAll(newFrames)
        if (newWidth != width) {
            width = newWidth
            layout = CapeLayout(newWidth)
            edgeSources = layout.edgeSources()
            elytra = scaledElytra()
            touched = IntArray(newWidth * newWidth / 2)
            stamp = 0
        }

        frames.forEach(::prepare)
        currentFrame = 0
        revision++
    }

    companion object {
        /**
         * Undo history cap. Replacing the largest animation with another takes 64 MiB, and must survive the
         * strokes that follow it.
         */
        const val DEFAULT_HISTORY_BYTES = 128 shl 20

        internal const val BYTES_PER_PIXEL = 12
        private const val INITIAL_EDIT = 1024
        private const val ALPHA_SHIFT = 24

        /** Whether an image of this size is a cape texture: 2:1, or a vertical strip of 2:1 frames. */
        fun isCapeLayout(width: Int, height: Int): Boolean =
            width >= 2 && width % 2 == 0 && height >= width / 2 && height % (width / 2) == 0

        fun blank(width: Int = 64, historyBytes: Int = DEFAULT_HISTORY_BYTES, defaultElytra: CapeImage? = null): CapeDocument {
            require(width in LocalCape.WIDTHS) { "Unsupported cape width $width" }
            return CapeDocument(width, listOf(IntArray(width * width / 2)), LocalCape.DEFAULT_FRAME_MILLIS, historyBytes, defaultElytra)
        }

        /** Copies [cape]'s frames; the document never writes to the cape's arrays. */
        fun from(cape: LocalCape, historyBytes: Int = DEFAULT_HISTORY_BYTES, defaultElytra: CapeImage? = null): CapeDocument =
            CapeDocument(cape.width, cape.frames.map { it.copyOf() }, cape.frameMillis, historyBytes, defaultElytra)
    }
}
