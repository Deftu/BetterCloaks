package dev.deftu.bettercloaks.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/** Sends the mouse to [gestures]. Allocates nothing of its own. */
fun Modifier.viewInput(gestures: ViewGestures): Modifier = pointerInput(gestures) {
    val input = ViewInput(gestures)
    awaitPointerEventScope {
        while (true) input.handle(awaitPointerEvent())
    }
}

private class ViewInput(private val gestures: ViewGestures) {
    private enum class Drag { NONE, PAINT, TURN, MOVE }

    private var drag = Drag.NONE
    private var button = LEFT
    private var lastX = 0f
    private var lastY = 0f

    fun handle(event: PointerEvent) {
        val change = event.changes[0]
        val x = change.position.x
        val y = change.position.y
        when (event.type) {
            PointerEventType.Scroll -> gestures.zoom(x, y, -change.scrollDelta.y)
            PointerEventType.Press -> if (drag == Drag.NONE) press(event, x, y)
            PointerEventType.Release -> if (drag != Drag.NONE && !held(event.buttons)) release()
            PointerEventType.Move -> move(x, y)
        }

        if (event.type == PointerEventType.Exit) gestures.leave() else gestures.hover(x, y)
        lastX = x
        lastY = y
        change.consume()
    }

    private fun press(event: PointerEvent, x: Float, y: Float) {
        button = when {
            event.buttons.isPrimaryPressed -> LEFT
            event.buttons.isSecondaryPressed -> RIGHT
            event.buttons.isTertiaryPressed -> MIDDLE
            else -> return
        }
        drag = when {
            event.keyboardModifiers.isShiftPressed -> Drag.MOVE
            button == MIDDLE || !gestures.press(x, y, erase = button == RIGHT) -> Drag.TURN
            else -> Drag.PAINT
        }
    }

    private fun held(buttons: PointerButtons) = when (button) {
        LEFT -> buttons.isPrimaryPressed
        RIGHT -> buttons.isSecondaryPressed
        else -> buttons.isTertiaryPressed
    }

    private fun move(x: Float, y: Float) {
        when (drag) {
            Drag.NONE -> Unit
            Drag.PAINT -> gestures.drag(x, y)
            Drag.TURN -> gestures.turn(x - lastX, y - lastY)
            Drag.MOVE -> gestures.move(x - lastX, y - lastY)
        }
    }

    private fun release() {
        if (drag == Drag.PAINT) gestures.release()
        drag = Drag.NONE
    }

    private companion object {
        const val LEFT = 0
        const val RIGHT = 1
        const val MIDDLE = 2
    }
}
