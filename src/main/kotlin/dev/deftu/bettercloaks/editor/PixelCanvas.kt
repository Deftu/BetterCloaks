@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toArgb
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.theme.PolyTheme

/** The texture at the current zoom, to paint on. */
@Composable
fun PixelCanvas(state: EditorState, modifier: Modifier = Modifier) {
    val renderer = remember(state) { CanvasRenderer(state) }
    val gestures = remember(state) { CanvasGestures(state) }
    val theme = PolyTheme.current
    renderer.outlineColour = theme.textColor.copy(alpha = OUTLINE_ALPHA).toArgb()
    renderer.hoverColour = theme.textColor.toArgb()
    renderer.wear = state.wear

    Spacer(
        modifier
            .clipToBounds()
            .viewInput(gestures)
            .drawBehind {
                if (state.frame.longValue == 0L) return@drawBehind
                renderer.layout(size.width, size.height)
                drawPoly(renderer.submit)
            },
    )
}

private const val OUTLINE_ALPHA = 0.75f
