@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.deftu.bettercloaks.editor.banner.BannerDialog
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ConfirmDialog
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton

/** The open [EditorState.dialog], if any. [onSaveAndLeave] and [onLeave] come from the leave prompt. */
@Composable
fun EditorDialogs(state: EditorState, onSaveAndLeave: () -> Unit, onLeave: () -> Unit, modifier: Modifier = Modifier) {
    when (state.dialog) {
        EditorDialog.NONE -> Unit
        EditorDialog.IMPORT -> ModalDialog(
            state::dismissDialog,
            modifier,
            title = { DialogTitle(editorText("bettercloaks.editor.import.choice.title")) },
            buttons = {
                TextButton(editorText("bettercloaks.editor.cancel"), state::dismissDialog, style = ControlStyle.Ghost)
                TextButton(editorText("bettercloaks.editor.import.front"), { state.confirmImport(false) })
                TextButton(editorText("bettercloaks.editor.import.layout"), { state.confirmImport(true) }, style = ControlStyle.Primary)
            },
        ) {
            Text(editorText("bettercloaks.editor.import.choice.text"))
        }
        EditorDialog.LEAVE -> ModalDialog(
            state::dismissDialog,
            modifier,
            title = { DialogTitle(editorText("bettercloaks.editor.leave.title")) },
            buttons = {
                TextButton(editorText("bettercloaks.editor.leave.discard"), onLeave, style = ControlStyle.Danger)
                TextButton(editorText("bettercloaks.editor.cancel"), state::dismissDialog, style = ControlStyle.Ghost)
                TextButton(editorText("bettercloaks.editor.save"), onSaveAndLeave, style = ControlStyle.Primary)
            },
        ) {
            Text(editorText("bettercloaks.editor.leave.text"))
        }
        EditorDialog.CLEAR -> ConfirmDialog(
            editorText("bettercloaks.editor.clear.title"),
            editorText("bettercloaks.editor.clear.text"),
            editorText("bettercloaks.editor.clear"),
            state::clear,
            state::dismissDialog,
            modifier,
            dismissLabel = editorText("bettercloaks.editor.cancel"),
            danger = true,
        )
        EditorDialog.BANNER -> state.document?.let { BannerDialog(it.width, state::applyBanner, state::dismissDialog, modifier) }
        EditorDialog.SHORTCUTS -> ShortcutsDialog(state::dismissDialog, modifier)
        EditorDialog.SHRINK -> ConfirmDialog(
            editorText("bettercloaks.editor.shrink.title"),
            editorText("bettercloaks.editor.shrink.text"),
            editorText("bettercloaks.editor.shrink.confirm"),
            state::confirmShrink,
            state::dismissDialog,
            modifier,
            dismissLabel = editorText("bettercloaks.editor.cancel"),
            danger = true,
        )
    }
}
