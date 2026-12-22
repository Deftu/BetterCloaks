package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.minecraft.preview.McContent

/**
 * The player wearing the cape. Left button paints onto the model with the selected tool, right
 * or middle button drags to turn the view, and the wheel zooms.
 */
@Composable
fun CapePreview(state: EditorState, modifier: Modifier = Modifier) {
    val scene = state.scene
    val input = modifier
        .clipToBounds()
        .pointerInput(state) {
            var painting = false
            var turning = false
            var lastX = 0f
            var lastY = 0f
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes[0]
                    val x = change.position.x
                    val y = change.position.y
                    when (event.type) {
                        PointerEventType.Scroll -> scene.zoom(-change.scrollDelta.y)
                        PointerEventType.Press -> when {
                            event.buttons.isPrimaryPressed && !turning && !painting -> {
                                painting = true
                                state.pressModel(x, y)
                            }
                            (event.buttons.isSecondaryPressed || event.buttons.isTertiaryPressed) && !painting -> turning = true
                        }
                        PointerEventType.Release -> {
                            if (painting && !event.buttons.isPrimaryPressed) {
                                painting = false
                                state.releaseModel()
                            }
                            if (turning && !event.buttons.isSecondaryPressed && !event.buttons.isTertiaryPressed) turning = false
                        }
                        PointerEventType.Move -> {
                            if (painting) state.dragModel(x, y)
                            if (turning) scene.turn(x - lastX, y - lastY)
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

                    state.hoverModel(x, y)
                    lastX = x
                    lastY = y
                    change.consume()
                }
            }
        }

    val renderer = remember(state) { PreviewRenderer(scene, state.textures) }
    DisposableEffect(renderer) { onDispose(renderer::close) }
    McContent(
        input.drawWithContent {
            drawContent()
            if (state.frame.longValue == 0L) return@drawWithContent
            scene.layout(size.width, size.height)
            drawPoly(scene.submitOutline)
        },
        maxPx = MAX_TARGET_PX,
        fadeInMillis = 0,
        render = renderer.render,
    )
}

// Large enough that the target always matches the panel pixel for pixel, so texels stay sharp.
private const val MAX_TARGET_PX = 8192
