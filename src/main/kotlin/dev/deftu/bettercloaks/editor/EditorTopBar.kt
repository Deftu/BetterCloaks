@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.local.LocalCape
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.Icon
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.Select
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.theme.PolyTheme

private val WIDTHS = LocalCape.WIDTHS.toList()

@Composable
fun EditorTopBar(
    state: EditorState,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The actions move to their own row when the window is too narrow for both.
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(editorText("bettercloaks.editor.title"), Modifier.align(Alignment.CenterVertically), style = PolyTheme.typography.titleSmall)
        Actions(state, onImport, onExport, onSave, onClose, Modifier.align(Alignment.CenterVertically))
    }
}

@Suppress("LongParameterList") // one callback per button
@Composable
private fun Actions(
    state: EditorState,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = state.document != null
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton("undo", editorText("bettercloaks.editor.undo"), state::undo, enabled = state.canUndo, size = ControlSize.Regular, tooltip = EditorHotkey.UNDO.hint)
        IconButton("redo", editorText("bettercloaks.editor.redo"), state::redo, enabled = state.canRedo, size = ControlSize.Regular, tooltip = EditorHotkey.REDO.hint)
        Spacer(Modifier.width(4.dp))
        TextButton(
            editorText("bettercloaks.editor.import"),
            onImport,
            enabled = ready && !state.fileDialogOpen,
            leading = { Icon("upload", null) },
        )
        TextButton(editorText("bettercloaks.editor.export"), onExport, enabled = ready && !state.fileDialogOpen)
        TextButton(
            editorText("bettercloaks.editor.banner"),
            { state.dialog = EditorDialog.BANNER },
            enabled = ready,
            leading = { Icon("layers", null) },
        )
        Select(
            state.width.intValue,
            WIDTHS,
            state::selectWidth,
            Modifier.width(112.dp),
            label = { editorText("bettercloaks.editor.resolution.option", it, it / 2) },
            enabled = ready,
            contentDescription = editorText("bettercloaks.editor.resolution"),
        )
        TextButton(
            editorText("bettercloaks.editor.clear"),
            { state.dialog = EditorDialog.CLEAR },
            style = ControlStyle.Ghost,
            enabled = ready,
        )
        TextButton(
            when (state.saveStatus) {
                SaveStatus.IDLE -> editorText("bettercloaks.editor.save")
                SaveStatus.SAVING -> editorText("bettercloaks.editor.saving")
                SaveStatus.SAVED -> editorText("bettercloaks.editor.saved")
            },
            onSave,
            style = ControlStyle.Primary,
            enabled = ready && state.saveStatus == SaveStatus.IDLE,
            leading = if (state.saveStatus == SaveStatus.SAVED) ({ Icon("tick", null) }) else null,
        )
        IconButton(
            "keyboard",
            editorText("bettercloaks.editor.shortcuts"),
            { state.dialog = EditorDialog.SHORTCUTS },
            enabled = ready,
            size = ControlSize.Regular,
            tooltip = EditorHotkey.SHORTCUTS.hint,
        )
        IconButton("close", editorText("bettercloaks.editor.close"), onClose, size = ControlSize.Regular)
    }
}
