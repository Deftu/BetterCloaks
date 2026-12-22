@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import org.polyfrost.design.ui.components.ColorSwatchButton
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.SegmentedChips
import org.polyfrost.design.ui.components.Slider
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.transparencyCheckerboard
import org.polyfrost.design.ui.theme.PolyTheme

private val TOOLS = CapeTool.entries.toList()

@Composable
fun EditorToolbar(state: EditorState, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SegmentedChips(TOOLS, state.tool, state::selectTool, label = ::toolName, size = ControlSize.Compact)
        TooltipBox(editorText("bettercloaks.editor.brushSize")) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Slider(
                    state.brushSize.intValue.toFloat(),
                    { state.selectBrushSize(it.toInt()) },
                    Modifier.width(80.dp),
                    range = 1f..EditorState.MAX_BRUSH.toFloat(),
                    step = 1f,
                    contentDescription = editorText("bettercloaks.editor.brushSize"),
                    size = ControlSize.Compact,
                )
                Text(
                    editorText("bettercloaks.editor.brushSize.value", state.brushSize.intValue),
                    Modifier.width(38.dp),
                    color = theme.textColorSecondary,
                    style = PolyTheme.typography.label,
                )
            }
        }
        TooltipBox(editorText("bettercloaks.editor.colour")) {
            ColorSwatchButton(Color(state.colour.intValue), { state.selectColour(it.toArgb()) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (argb in state.recentColours) {
                key(argb) { RecentColour(argb, { state.selectColour(argb) }) }
            }
        }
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

private fun toolName(tool: CapeTool) = when (tool) {
    CapeTool.PENCIL -> editorText("bettercloaks.editor.tool.pencil")
    CapeTool.ERASER -> editorText("bettercloaks.editor.tool.eraser")
    CapeTool.FILL -> editorText("bettercloaks.editor.tool.fill")
    CapeTool.PICKER -> editorText("bettercloaks.editor.tool.picker")
    CapeTool.SELECT -> editorText("bettercloaks.editor.tool.select")
}
