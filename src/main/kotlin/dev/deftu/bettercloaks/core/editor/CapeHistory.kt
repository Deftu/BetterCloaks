package dev.deftu.bettercloaks.core.editor

/**
 * Undo and redo stacks, bounded by an estimate of the bytes they hold. When a new step pushes
 * the total over [limitBytes], the oldest steps are dropped.
 */
internal class CapeHistory(private val limitBytes: Long) {
    sealed class Step(val bytes: Long)

    /** Pixel steps hold the frame array itself, so they still apply after frames are reordered. */
    class Pixels(val frame: IntArray, val indices: IntArray, val before: IntArray, val after: IntArray) :
        Step(STEP_BYTES + indices.size.toLong() * CapeDocument.BYTES_PER_PIXEL)

    class FrameAdded(val index: Int, val frame: IntArray) : Step(STEP_BYTES + frame.size * 4L)

    class FrameRemoved(val index: Int, val frame: IntArray) : Step(STEP_BYTES + frame.size * 4L)

    class FramesReplaced(val before: List<IntArray>, val after: List<IntArray>, val millisBefore: Int, val millisAfter: Int, val indexBefore: Int, val indexAfter: Int) :
        Step(STEP_BYTES + (before.sumOf { it.size.toLong() } + after.sumOf { it.size.toLong() }) * 4L)

    class FrameMoved(val from: Int, val to: Int) : Step(STEP_BYTES)

    private val undo = ArrayDeque<Step>()
    private val redo = ArrayDeque<Step>()

    var bytes = 0L
        private set

    val canUndo get() = undo.isNotEmpty()
    val canRedo get() = redo.isNotEmpty()

    fun push(step: Step) {
        while (redo.isNotEmpty()) bytes -= redo.removeLast().bytes
        undo.addLast(step)
        bytes += step.bytes
        // The newest step always stays, so a big import can be undone.
        while (bytes > limitBytes && undo.size > 1) bytes -= undo.removeFirst().bytes
    }

    fun popUndo(): Step? = undo.removeLastOrNull()?.also { redo.addLast(it) }

    fun popRedo(): Step? = redo.removeLastOrNull()?.also { undo.addLast(it) }

    fun clear() {
        undo.clear()
        redo.clear()
        bytes = 0L
    }

    private companion object {
        const val STEP_BYTES = 64L
    }
}
