package dev.deftu.bettercloaks.editor

class ModelGestures(private val state: EditorState) : ViewGestures {
    override fun press(x: Float, y: Float, erase: Boolean): Boolean = state.pressModel(x, y, erase)

    override fun drag(x: Float, y: Float) = state.dragModel(x, y)

    override fun release() = state.releaseModel()

    override fun turn(dx: Float, dy: Float) = state.scene.turn(dx, dy)

    override fun move(dx: Float, dy: Float) = state.scene.move(dx, dy)

    override fun zoom(x: Float, y: Float, steps: Float) = state.scene.zoom(steps)

    override fun hover(x: Float, y: Float) = state.hoverModel(x, y)

    override fun leave() = state.leaveView()
}
