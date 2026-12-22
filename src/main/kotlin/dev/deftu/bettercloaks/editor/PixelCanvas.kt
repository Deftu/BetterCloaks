@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.theme.PolyTheme

/**
 * The texture at the current zoom. Left button paints with the selected tool, right or middle
 * button drags the view, and the wheel zooms around the pointer. Pointer handling allocates
 * nothing of its own.
 */
@Composable
fun PixelCanvas(state: EditorState, modifier: Modifier = Modifier) {
    val renderer = remember(state) { CanvasRenderer(state) }
    val theme = PolyTheme.current
    renderer.outlineColour = theme.textColor.copy(alpha = OUTLINE_ALPHA).toArgb()
    renderer.hoverColour = theme.textColor.toArgb()
    renderer.wear = state.wear

    Spacer(
        modifier
            .clipToBounds()
            .pointerInput(state) {
                var painting = false
                var panning = false
                var lastX = 0f
                var lastY = 0f
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes[0]
                        val x = change.position.x
                        val y = change.position.y
                        val view = state.view
                        when (event.type) {
                            PointerEventType.Scroll -> view.zoomAt(x, y, -change.scrollDelta.y)
                            PointerEventType.Press -> when {
                                event.buttons.isPrimaryPressed && !panning && !painting -> {
                                    painting = true
                                    state.press(view.texelX(x), view.texelY(y))
                                }
                                (event.buttons.isSecondaryPressed || event.buttons.isTertiaryPressed) && !painting -> panning = true
                            }
                            PointerEventType.Release -> {
                                if (painting && !event.buttons.isPrimaryPressed) {
                                    painting = false
                                    state.release()
                                }
                                if (panning && !event.buttons.isSecondaryPressed && !event.buttons.isTertiaryPressed) panning = false
                            }
                            PointerEventType.Move -> {
                                if (painting) state.drag(view.texelX(x), view.texelY(y))
                                if (panning) view.pan(x - lastX, y - lastY)
                            }
                            PointerEventType.Exit -> {
                                state.hoverX = Int.MIN_VALUE
                                state.hoverY = Int.MIN_VALUE
                                lastX = x
                                lastY = y
                                change.consume()
                                continue
                            }
                        }

                        state.hoverX = view.texelX(x)
                        state.hoverY = view.texelY(y)
                        lastX = x
                        lastY = y
                        change.consume()
                    }
                }
            }
            .drawBehind {
                if (state.frame.longValue == 0L) return@drawBehind
                renderer.layout(size.width, size.height)
                drawPoly(renderer.submit)
            },
    )
}

private const val OUTLINE_ALPHA = 0.75f
