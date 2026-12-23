@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.editor.CapeTool
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ColorSwatchButton
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Divider
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.components.transparencyCheckerboard
import org.polyfrost.design.ui.theme.PolyTheme

private val TOOLS = listOf(
    ToolButton(CapeTool.PENCIL, EditorHotkey.PENCIL, "pencil"),
    ToolButton(CapeTool.ERASER, EditorHotkey.ERASER, "eraser"),
    ToolButton(CapeTool.FILL, EditorHotkey.FILL, "fill"),
    ToolButton(CapeTool.PICKER, EditorHotkey.PICKER, "picker"),
    ToolButton(CapeTool.SELECT, EditorHotkey.SELECT, "select"),
)
private val DIVIDER_WIDTH = 24.dp

/** The tools, brush size and colours, in a strip next to the model. */
@Composable
fun EditorToolbar(state: EditorState, modifier: Modifier = Modifier) {
    Column(
        modifier
            .cardSurface(hoverGlow = false, border = CardBorder.Solid)
            .verticalScroll(rememberScrollState())
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (button in TOOLS) {
            IconButton(
                button.icon,
                editorText(button.hotkey.text),
                { state.selectTool(button.tool) },
                size = ControlSize.Regular,
                selected = state.tool == button.tool,
                tooltip = button.hotkey.hint,
            )
        }
        Divider(Modifier.width(DIVIDER_WIDTH))
        BrushSize(state)
        Divider(Modifier.width(DIVIDER_WIDTH))
        TooltipBox(editorText("bettercloaks.editor.colour")) {
            ColorSwatchButton(Color(state.colour.intValue), { state.selectColour(it.toArgb()) })
        }
        for (argb in state.recentColours) {
            key(argb) { RecentColour(argb, { state.selectColour(argb) }) }
        }
    }
}

@Composable
private fun BrushSize(state: EditorState) {
    val size = state.brushSize.intValue
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            "plus",
            editorText(EditorHotkey.BIGGER_BRUSH.text),
            { state.stepBrushSize(1) },
            enabled = size < EditorState.MAX_BRUSH,
            size = ControlSize.Compact,
            tooltip = EditorHotkey.BIGGER_BRUSH.hint,
        )
        TooltipBox(editorText("bettercloaks.editor.brushSize")) {
            Text(editorText("bettercloaks.editor.brushSize.value", size), color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.label)
        }
        IconButton(
            "minus",
            editorText(EditorHotkey.SMALLER_BRUSH.text),
            { state.stepBrushSize(-1) },
            enabled = size > 1,
            size = ControlSize.Compact,
            tooltip = EditorHotkey.SMALLER_BRUSH.hint,
        )
    }
}

@Composable
private fun RecentColour(argb: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    val shape = PolyTheme.shapes.field
    TooltipBox(editorText("bettercloaks.editor.recentColour"), modifier) {
        Box(
            Modifier
                .size(20.dp)
                .clip(shape)
                .transparencyCheckerboard(5.dp)
                .background(Color(argb), shape)
                .border(1.dp, theme.borderColor, shape)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onClick),
        )
    }
}

private class ToolButton(val tool: CapeTool, val hotkey: EditorHotkey, icon: String) {
    val icon = "/assets/bettercloaks/icons/$icon.svg"
}
