package dev.deftu.bettercloaks.editor

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import dev.deftu.bettercloaks.core.editor.CapeTool

/**
 * The editor's keyboard shortcuts. [text] is the lang key of what it does and [label] what's
 * printed on the key, or a lang key for keys with a name. Minecraft keeps Ctrl+B for the narrator.
 */
enum class EditorHotkey(
    val group: Group,
    val text: String,
    private val key: Key,
    private val label: String,
    val command: Boolean = false,
    private val shift: Boolean = false,
    val action: suspend EditorState.() -> Unit,
) {
    PENCIL(Group.PAINT, "bettercloaks.editor.tool.pencil", Key.B, "B", action = { selectTool(CapeTool.PENCIL) }),
    ERASER(Group.PAINT, "bettercloaks.editor.tool.eraser", Key.E, "E", action = { selectTool(CapeTool.ERASER) }),
    FILL(Group.PAINT, "bettercloaks.editor.tool.fill", Key.G, "G", action = { selectTool(CapeTool.FILL) }),
    PICKER(Group.PAINT, "bettercloaks.editor.tool.picker", Key.I, "I", action = { selectTool(CapeTool.PICKER) }),
    SELECT(Group.PAINT, "bettercloaks.editor.tool.select", Key.M, "M", action = { selectTool(CapeTool.SELECT) }),
    SMALLER_BRUSH(Group.PAINT, "bettercloaks.editor.hotkey.smallerBrush", Key.LeftBracket, "[", action = { stepBrushSize(-1) }),
    BIGGER_BRUSH(Group.PAINT, "bettercloaks.editor.hotkey.biggerBrush", Key.RightBracket, "]", action = { stepBrushSize(1) }),
    AUTO_EDGES(Group.PAINT, "bettercloaks.editor.autoEdges", Key.A, "A", action = { toggleAutoEdges() }),
    MIRROR(Group.PAINT, "bettercloaks.editor.mirror", Key.H, "H", action = { toggleMirror() }),
    MIRROR_FRONT_BACK(Group.PAINT, "bettercloaks.editor.mirrorFrontBack", Key.F, "F", action = { toggleMirrorFrontBack() }),

    WEAR(Group.VIEW, "bettercloaks.editor.hotkey.wear", Key.V, "V", action = { nextWear() }),
    MOTION(Group.VIEW, "bettercloaks.editor.hotkey.motion", Key.W, "W", action = { nextMotion() }),
    BODY(Group.VIEW, "bettercloaks.editor.hotkey.body", Key.X, "X", action = { toggleBody() }),
    RESET_VIEW(Group.VIEW, "bettercloaks.editor.resetView", Key.R, "R", action = { resetViews() }),

    PREVIOUS_FRAME(Group.FRAMES, "bettercloaks.editor.hotkey.previousFrame", Key.Comma, ",", action = { stepFrame(-1) }),
    NEXT_FRAME(Group.FRAMES, "bettercloaks.editor.hotkey.nextFrame", Key.Period, ".", action = { stepFrame(1) }),
    MOVE_FRAME_LEFT(Group.FRAMES, "bettercloaks.editor.frame.moveLeft", Key.Comma, ",", shift = true, action = { moveFrame(-1) }),
    MOVE_FRAME_RIGHT(Group.FRAMES, "bettercloaks.editor.frame.moveRight", Key.Period, ".", shift = true, action = { moveFrame(1) }),
    ADD_FRAME(Group.FRAMES, "bettercloaks.editor.frame.add", Key.N, "N", action = { addFrame() }),
    DUPLICATE_FRAME(Group.FRAMES, "bettercloaks.editor.frame.duplicate", Key.D, "D", action = { duplicateFrame() }),
    DELETE_FRAME(Group.FRAMES, "bettercloaks.editor.frame.delete", Key.Delete, "bettercloaks.key.delete", shift = true, action = { deleteFrame() }),
    COPY(Group.FRAMES, "bettercloaks.editor.copy", Key.C, "C", command = true, action = { copy() }),
    PASTE(Group.FRAMES, "bettercloaks.editor.paste", Key.V, "V", command = true, action = { paste() }),
    PASTE_ON_ALL(Group.FRAMES, "bettercloaks.editor.pasteOnAll", Key.V, "V", command = true, shift = true, action = { pasteOnAllFrames() }),
    PLAY(Group.FRAMES, "bettercloaks.editor.animate", Key.P, "P", action = { if (frameCount.intValue > 1) toggleAnimate() }),

    UNDO(Group.FILE, "bettercloaks.editor.undo", Key.Z, "Z", command = true, action = { undo() }),
    REDO(Group.FILE, "bettercloaks.editor.redo", Key.Y, "Y", command = true, action = { redo() }),
    SAVE(Group.FILE, "bettercloaks.editor.save", Key.S, "S", command = true, action = { save() }),
    IMPORT(Group.FILE, "bettercloaks.editor.import", Key.O, "O", command = true, action = { import() }),
    EXPORT(Group.FILE, "bettercloaks.editor.export", Key.E, "E", command = true, action = { export() }),
    BANNER(Group.FILE, "bettercloaks.editor.banner", Key.T, "T", action = { dialog = EditorDialog.BANNER }),
    CLEAR(Group.FILE, "bettercloaks.editor.clear", Key.N, "N", command = true, action = { dialog = EditorDialog.CLEAR }),
    SHORTCUTS(Group.FILE, "bettercloaks.editor.shortcuts", Key.F1, "F1", action = { dialog = EditorDialog.SHORTCUTS }),
    ;

    /** The names of the keys to hold and press, in order. */
    val keys: List<String>
        get() = buildList {
            if (command) add(editorText(if (MAC) "bettercloaks.key.command" else "bettercloaks.key.control"))
            if (shift) add(editorText("bettercloaks.key.shift"))
            add(if (label.length > 2) editorText(label) else label)
        }

    /** What it does, with its keys, for a tooltip. */
    val hint: String get() = editorText("bettercloaks.editor.hotkey.hint", editorText(text), keys.joinToString("+"))

    enum class Group(val text: String) {
        PAINT("bettercloaks.editor.shortcuts.paint"),
        VIEW("bettercloaks.editor.shortcuts.view"),
        FRAMES("bettercloaks.editor.shortcuts.frames"),
        FILE("bettercloaks.editor.shortcuts.file"),
    }

    companion object {
        /** These belong to a text field while one is being typed in. */
        val TEXT = setOf(UNDO, REDO, COPY, PASTE)

        private val MAC = System.getProperty("os.name").startsWith("Mac")

        fun of(event: KeyEvent): EditorHotkey? {
            if (event.isAltPressed) return null
            val command = event.isCtrlPressed || event.isMetaPressed
            if (command && event.isShiftPressed && event.key == Key.Z) return REDO
            return entries.firstOrNull { it.key == event.key && it.command == command && it.shift == event.isShiftPressed }
        }
    }
}
