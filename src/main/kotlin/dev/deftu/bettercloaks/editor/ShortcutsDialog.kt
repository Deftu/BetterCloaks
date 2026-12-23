@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Shortcut
import org.polyfrost.design.ui.components.ShortcutGroup
import org.polyfrost.design.ui.components.ShortcutInput
import org.polyfrost.design.ui.components.ShortcutSheetDialog

private const val COLUMNS = 3
private val WIDTH = 1100.dp

/** Lists every [EditorHotkey], plus what the mouse does and the keys that work on a selection. */
@Composable
fun ShortcutsDialog(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val groups = remember {
        val hotkeys = EditorHotkey.Group.entries.map { group ->
            ShortcutGroup(
                editorText(group.text),
                EditorHotkey.entries.filter { it.group == group }.map { hotkey ->
                    Shortcut(editorText(hotkey.text), hotkey.keys.map { ShortcutInput.Key(it) })
                },
            )
        }
        val selection = ShortcutGroup(
            editorText("bettercloaks.editor.shortcuts.selection"),
            listOf(
                Shortcut(editorText("bettercloaks.editor.shortcuts.selection.move"), listOf(ShortcutInput.Arrows)),
                Shortcut(editorText("bettercloaks.editor.shortcuts.selection.erase"), editorText("bettercloaks.key.delete")),
                Shortcut(editorText("bettercloaks.editor.shortcuts.selection.drop"), editorText("bettercloaks.key.escape")),
            ),
        )
        val mouse = ShortcutGroup(
            editorText("bettercloaks.editor.shortcuts.mouse"),
            listOf(
                mouse("paint", "bettercloaks.mouse.left"),
                mouse("erase", "bettercloaks.mouse.right"),
                mouse("turn", "bettercloaks.mouse.middle"),
                mouse("move", "bettercloaks.key.shift", "bettercloaks.mouse.drag"),
            ),
        )
        // After painting, so the three columns come out about as tall as each other.
        hotkeys.toMutableList().apply { addAll(1, listOf(selection, mouse)) }
    }
    ShortcutSheetDialog(
        groups,
        onDismiss,
        modifier,
        title = editorText("bettercloaks.editor.shortcuts"),
        columns = COLUMNS,
        width = WIDTH,
        closeLabel = editorText("bettercloaks.editor.close"),
    )
}

private fun mouse(action: String, vararg inputs: String) =
    Shortcut(editorText("bettercloaks.editor.shortcuts.mouse.$action"), inputs.map { ShortcutInput.Key(editorText(it)) })
