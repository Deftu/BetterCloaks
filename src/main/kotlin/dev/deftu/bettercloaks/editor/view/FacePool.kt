package dev.deftu.bettercloaks.editor.view

/** Reused [TexelFace] objects for geometry rebuilt every frame. */
class FacePool {
    private var faces = arrayOfNulls<TexelFace>(INITIAL)

    var count = 0
        private set

    fun clear() {
        count = 0
    }

    fun next(): TexelFace {
        if (count == faces.size) faces = faces.copyOf(faces.size * 2)
        val face = faces[count] ?: TexelFace().also { faces[count] = it }
        count++
        return face
    }

    operator fun get(i: Int): TexelFace = checkNotNull(faces[i])

    private companion object {
        const val INITIAL = 256
    }
}
