@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.theme.PolyTheme

/** The flat, pixel-exact view of the part of the texture the model uses, with the painting aids. */
@Composable
fun UnfoldedPanel(state: EditorState, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    Column(
        modifier.cardSurface(hoverGlow = false, border = CardBorder.Solid).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(editorText("bettercloaks.editor.unfolded"), Modifier.weight(1f), color = theme.textColorSecondary, style = PolyTheme.typography.label)
            IconButton("maximise", editorText("bettercloaks.editor.fit"), state.view::fit)
        }
        PixelCanvas(state, Modifier.weight(1f).fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(
                editorText("bettercloaks.editor.autoEdges"),
                state.autoEdges,
                state::toggleAutoEdges,
                size = ControlSize.Compact,
                contentDescription = editorText("bettercloaks.editor.autoEdges.description"),
            )
            Chip(
                editorText("bettercloaks.editor.mirror"),
                state.mirror,
                state::toggleMirror,
                size = ControlSize.Compact,
                contentDescription = editorText("bettercloaks.editor.mirror.description"),
            )
            Chip(
                editorText("bettercloaks.editor.mirrorFrontBack"),
                state.mirrorFrontBack,
                state::toggleMirrorFrontBack,
                size = ControlSize.Compact,
                contentDescription = editorText("bettercloaks.editor.mirrorFrontBack.description"),
            )
            ClipButtons(state)
        }
    }
}

@Composable
private fun ClipButtons(state: EditorState) {
    ClipButton(EditorHotkey.COPY, state::copy, enabled = state.document != null)
    ClipButton(EditorHotkey.PASTE, state::paste, enabled = state.canPaste)
    if (state.frameCount.intValue > 1) ClipButton(EditorHotkey.PASTE_ON_ALL, state::pasteOnAllFrames, enabled = state.canPaste)
}

@Composable
private fun ClipButton(hotkey: EditorHotkey, onClick: () -> Unit, enabled: Boolean) {
    TooltipBox(hotkey.hint) { TextButton(editorText(hotkey.text), onClick, size = ControlSize.Compact, enabled = enabled) }
}
