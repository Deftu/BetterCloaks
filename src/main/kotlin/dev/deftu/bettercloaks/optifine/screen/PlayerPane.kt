@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.editor.MotionChips
import dev.deftu.bettercloaks.editor.PlayerPreview
import dev.deftu.bettercloaks.editor.PreviewScene
import dev.deftu.bettercloaks.editor.WearChips
import kotlinx.coroutines.delay
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.theme.PolyTheme

/** The player wearing OptiFine's own render of the design. */
@Composable
fun PlayerPane(model: EditorModel, modifier: Modifier = Modifier) {
    val player = model.player
    val key = model.draft.previewKey()
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        val wait = model.previews.delayFor(key)
        if (wait > 0) delay(wait)
        model.previews.request(key)
    }
    LaunchedEffect(player) {
        val tick: (Long) -> Unit = player::onFrame
        while (true) withFrameNanos(tick)
    }

    Box(modifier.cardSurface(hoverGlow = false, border = CardBorder.Solid)) {
        PlayerPreview(player.scene, player, player.frame::longValue, Modifier.fillMaxSize().turnable(player.scene))
        WearChips(player.wear, player::selectWear, Modifier.align(Alignment.TopStart).padding(8.dp))
        MotionChips(player.wear, player.motion, player::selectMotion, Modifier.align(Alignment.TopEnd).padding(8.dp))
        Text(
            tr("bettercloaks.optifine.preview.hint"),
            Modifier.align(Alignment.BottomStart).padding(10.dp),
            color = PolyTheme.current.textColorSecondary,
            style = PolyTheme.typography.small,
        )
        if (key != null && model.failedPreview == key) {
            Text(
                tr("bettercloaks.optifine.preview.failed"),
                Modifier.align(Alignment.BottomCenter).padding(bottom = STATUS_BOTTOM),
                color = PolyTheme.current.error,
                style = PolyTheme.typography.small,
            )
        } else if (key != model.previewKey) {
            ProgressBar(null, Modifier.align(Alignment.BottomCenter).padding(bottom = STATUS_BOTTOM).width(80.dp))
        }

        IconButton("refresh", tr("bettercloaks.editor.resetView"), player.scene::resetView, Modifier.align(Alignment.BottomEnd).padding(6.dp))
    }
}

private val STATUS_BOTTOM = 40.dp

private fun Modifier.turnable(scene: PreviewScene) = clipToBounds()
    .pointerInput(scene) { detectDragGestures { _, by -> scene.turn(by.x, by.y) } }
    .pointerInput(scene) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type != PointerEventType.Scroll) continue
                scene.zoom(-event.changes[0].scrollDelta.y)
                event.changes[0].consume()
            }
        }
    }
