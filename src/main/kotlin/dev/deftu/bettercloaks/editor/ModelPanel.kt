@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.editor.CapeTool
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.SegmentedChips
import org.polyfrost.design.ui.components.Slider
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.theme.PolyTheme
import kotlin.math.roundToInt

private val WEARS = PreviewWear.entries.toList()
private val MOTIONS = PreviewMotion.entries.toList()

/** The paintable player model, with what it wears, how it moves and the view controls laid over it. */
@Composable
fun ModelPanel(state: EditorState, modifier: Modifier = Modifier) {
    Box(modifier.cardSurface(hoverGlow = false, border = CardBorder.Solid)) {
        CapePreview(state, Modifier.fillMaxSize())
        if (state.document == null) {
            Text(editorText("bettercloaks.editor.loading"), Modifier.align(Alignment.Center), color = PolyTheme.current.textColorSecondary)
        }

        SegmentedChips(
            WEARS,
            state.wear,
            state::selectWear,
            Modifier.align(Alignment.TopStart).padding(8.dp),
            label = ::wearName,
            size = ControlSize.Compact,
        )
        SegmentedChips(
            MOTIONS,
            state.motion,
            state::selectMotion,
            Modifier.align(Alignment.TopEnd).padding(8.dp),
            label = ::motionName,
            size = ControlSize.Compact,
        )
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                editorText(if (state.tool == CapeTool.SELECT) "bettercloaks.editor.preview.hint.select" else "bettercloaks.editor.preview.hint"),
                Modifier.weight(1f).padding(4.dp),
                color = PolyTheme.current.textColorSecondary,
                style = PolyTheme.typography.small,
            )
            BodyOpacity(state)
            if (state.frameCount.intValue > 1) {
                Chip(
                    editorText("bettercloaks.editor.animate"),
                    state.animate,
                    state::toggleAnimate,
                    size = ControlSize.Compact,
                    contentDescription = editorText("bettercloaks.editor.animate.description"),
                )
            }
            IconButton("refresh", editorText("bettercloaks.editor.resetView"), state.scene::resetView, tooltip = EditorHotkey.RESET_VIEW.hint)
        }
    }
}

@Composable
private fun BodyOpacity(state: EditorState, modifier: Modifier = Modifier) {
    val percent = state.bodyOpacity.intValue
    TooltipBox(editorText("bettercloaks.editor.body.description"), modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(editorText("bettercloaks.editor.body"), color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.label)
            Slider(
                percent.toFloat(),
                { state.selectBodyOpacity(it.roundToInt()) },
                Modifier.width(80.dp),
                range = 0f..100f,
                step = 10f,
                contentDescription = editorText("bettercloaks.editor.body.opacity"),
                size = ControlSize.Compact,
            )
            Text(
                editorText("bettercloaks.editor.body.value", percent),
                Modifier.width(34.dp),
                color = PolyTheme.current.textColorSecondary,
                style = PolyTheme.typography.label,
            )
        }
    }
}

private fun wearName(wear: PreviewWear) = when (wear) {
    PreviewWear.CAPE -> editorText("bettercloaks.editor.wear.cape")
    PreviewWear.ELYTRA -> editorText("bettercloaks.editor.wear.elytra")
}

private fun motionName(motion: PreviewMotion) = when (motion) {
    PreviewMotion.STILL -> editorText("bettercloaks.editor.motion.still")
    PreviewMotion.WALK -> editorText("bettercloaks.editor.motion.walk")
    PreviewMotion.SPRINT -> editorText("bettercloaks.editor.motion.sprint")
    PreviewMotion.WIND -> editorText("bettercloaks.editor.motion.wind")
}
