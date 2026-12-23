package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.local.LocalCape
import dev.deftu.bettercloaks.core.source.CapeImage

/**
 * A local cape being edited. Not thread-safe. [resize], [clear] and importing a whole cape clear the undo
 * history; everything else can be undone.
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

    fun allEdgesMatchFront(): Boolean = frames.all(::edgesMatchFront)

    fun edgesMatchFront(frame: Int = currentFrame): Boolean = edgesMatchFront(frames[frame])

    /** The same for [pixels] laid out like one of the frames. */
    internal fun edgesMatchFront(pixels: IntArray): Boolean {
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
            is CapeHistory.FramesReplaced -> replaceFrames(step.before, step.millisBefore, step.indexBefore)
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
            is CapeHistory.FramesReplaced -> replaceFrames(step.after, step.millisAfter, step.indexAfter)
        }

        return true
    }

    /** Starts over with one blank frame. Clears the history. */
    fun clear() = reset(width, listOf(IntArray(width * height)), frameMillis)

    /** Writes [pixels] into the current frame at [at], as one undo step. */
    internal fun draw(pixels: IntArray, at: PixelRect) {
        beginEdit()
        for (y in 0 until at.height) {
            for (x in 0 until at.width) paint(at.x + x, at.y + y, pixels[y * at.width + x])
        }

        if (autoEdges) deriveEdges()
        if (editCount > 0) revision++
        finishEdit()
    }

    /** A copy of [frame] with [pixels] in it at [at]. */
    internal fun with(frame: IntArray, pixels: IntArray, at: PixelRect): IntArray {
        val changed = frame.copyOf()
        for (y in 0 until at.height) System.arraycopy(pixels, y * at.width, changed, (at.y + y) * width + at.x, at.width)
        return changed
    }

    /** Replaces every frame at the same resolution, as one undo step. */
    internal fun replaceAnimation(replacement: List<IntArray>, millis: Int, index: Int = 0) {
        finishEdit()
        for (frame in replacement) {
            clean(frame)
            if (autoEdges) copyEdges(frame)
        }

        history.push(CapeHistory.FramesReplaced(frames.toList(), replacement, frameMillis, millis, currentFrame, index))
        replaceFrames(replacement, millis, index)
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

        reset(newWidth, resized, frameMillis)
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
        return PixelScaling.fit(pixels, from.width, from.height, rect.width, rect.height)
    }

    /** Calls [action] with each elytra pixel's index in a frame and in [elytra]. */
    private inline fun eachElytraPixel(action: (Int, Int) -> Unit) {
        val rect = layout.rect(CapeFace.ELYTRA)
        for (y in 0 until rect.height) {
            for (x in 0 until rect.width) action((rect.y + y) * width + rect.x + x, y * rect.width + x)
        }
    }

    /** Cleans up a whole texture and gives it an elytra if it has none. */
    internal fun prepare(frame: IntArray) {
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

    private fun deriveAllEdges() {
        if (!allEdgesMatchFront()) replaceAnimation(frames.map { it.copyOf() }, frameMillis, currentFrame)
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

    /** Replaces everything. Clears the history. */
    internal fun reset(newWidth: Int, newFrames: List<IntArray>, millis: Int) {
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
        frameMillis = millis
        currentFrame = 0
        revision++
    }

    companion object {
        /**
         * Undo history cap. Replacing the largest animation with another takes 160 MiB, and must survive the
         * strokes that follow it.
         */
        const val DEFAULT_HISTORY_BYTES = 256 shl 20

        internal const val BYTES_PER_PIXEL = 12
        private const val INITIAL_EDIT = 1024
        private const val ALPHA_SHIFT = 24

        fun blank(width: Int = 64, historyBytes: Int = DEFAULT_HISTORY_BYTES, defaultElytra: CapeImage? = null): CapeDocument {
            require(width in LocalCape.WIDTHS) { "Unsupported cape width $width" }
            return CapeDocument(width, listOf(IntArray(width * width / 2)), LocalCape.DEFAULT_FRAME_MILLIS, historyBytes, defaultElytra)
        }

        /** Copies [cape]'s frames; the document never writes to the cape's arrays. */
        fun from(cape: LocalCape, historyBytes: Int = DEFAULT_HISTORY_BYTES, defaultElytra: CapeImage? = null): CapeDocument =
            CapeDocument(cape.width, cape.frames.map { it.copyOf() }, cape.frameMillis, historyBytes, defaultElytra)
    }
}
