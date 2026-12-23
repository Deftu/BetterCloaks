package dev.deftu.bettercloaks.editor

/** What the mouse does on one of the editor's two views, in that view's pixels. */
interface ViewGestures {
    /** Starts a stroke, with the eraser when [erase] is set. False when there's nothing to paint there. */
    fun press(x: Float, y: Float, erase: Boolean): Boolean

    fun drag(x: Float, y: Float)

    fun release()

    /** The middle button, or the left one next to what can be painted. */
    fun turn(dx: Float, dy: Float)

    /** Any button with Shift held. */
    fun move(dx: Float, dy: Float)

    fun zoom(x: Float, y: Float, steps: Float)

    fun hover(x: Float, y: Float)

    fun leave()
}
