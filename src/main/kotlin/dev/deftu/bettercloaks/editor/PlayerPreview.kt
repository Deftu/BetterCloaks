package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.minecraft.preview.McContent

/** The player as [scene] lays them out, wearing what [source] shows. Redraws whenever [frame] moves. */
@Composable
fun PlayerPreview(scene: PreviewScene, source: PreviewSource, frame: () -> Long, modifier: Modifier = Modifier) {
    val renderer = remember(scene, source) { PreviewRenderer(scene, source) }
    DisposableEffect(renderer) { onDispose(renderer::close) }
    McContent(
        modifier.drawWithContent {
            drawContent()
            if (frame() == 0L) return@drawWithContent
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
