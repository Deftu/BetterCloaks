package dev.deftu.bettercloaks.editor

/** The flat view can't turn, so everything that isn't painting slides it along. */
class CanvasGestures(private val state: EditorState) : ViewGestures {
    private val view = state.view

    override fun press(x: Float, y: Float, erase: Boolean): Boolean {
        val doc = state.document ?: return false
        val texelX = view.texelX(x)
        val texelY = view.texelY(y)
        if (texelX !in 0 until doc.width || texelY !in 0 until doc.height) {
            state.deselect()
            return false
        }

        state.press(texelX, texelY, erase)
        return true
    }

    override fun drag(x: Float, y: Float) = state.drag(view.texelX(x), view.texelY(y))

    override fun release() = state.release()

    override fun turn(dx: Float, dy: Float) = view.pan(dx, dy)

    override fun move(dx: Float, dy: Float) = view.pan(dx, dy)

    override fun zoom(x: Float, y: Float, steps: Float) = view.zoomAt(x, y, steps)

    override fun hover(x: Float, y: Float) {
        state.hoverX = view.texelX(x)
        state.hoverY = view.texelY(y)
    }

    override fun leave() = state.leaveView()
}
