package dev.deftu.bettercloaks.editor.view

/** Working buffers [TexelFace.emit] shares between faces; they only grow. */
class FaceScratch {
    var x = FloatArray(INITIAL)
        private set
    var y = FloatArray(INITIAL)
        private set
    var depth = FloatArray(INITIAL)
        private set
    var keys = IntArray(INITIAL)
        private set
    var topVertex = IntArray(INITIAL)
        private set
    var topColumn = IntArray(INITIAL)
        private set
    var bottomVertex = IntArray(INITIAL)
        private set
    var bottomColumn = IntArray(INITIAL)
        private set

    fun ensureCorners(count: Int) {
        if (x.size >= count) return
        val size = maxOf(count, x.size * 2)
        x = FloatArray(size)
        y = FloatArray(size)
        depth = FloatArray(size)
    }

    fun ensureCells(cells: Int, columns: Int) {
        if (keys.size < cells) keys = IntArray(maxOf(cells, keys.size * 2))
        if (topVertex.size <= columns) {
            val size = maxOf(columns + 1, topVertex.size * 2)
            topVertex = IntArray(size)
            topColumn = IntArray(size)
            bottomVertex = IntArray(size)
            bottomColumn = IntArray(size)
        }
    }

    private companion object {
        const val INITIAL = 1024
    }
}
