@file:OptIn(ExperimentalDesignUiApi::class, ExperimentalOneConfigUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.EscapeCloses
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.ToastHost
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeScreen
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigScreens

class EditorScreen private constructor(private val state: EditorState) : OneConfigComposeScreen(renderMode = RenderMode.Continuous) {
    private var discarded = false

    // Escape goes through the editor's own back handler, which asks first when there are unsaved changes.
    override val closeOnEscape: Boolean get() = false

    @Composable
    override fun Content() {
        val scope = rememberCoroutineScope()
        val focus = remember { FocusRequester() }
        var focused by remember { mutableStateOf(false) }
        var painting by remember { mutableStateOf(false) }
        val leave = remember { { state.requestLeave(::dismiss) } }
        EscapeCloses { if (!state.deselect()) leave() }
        LaunchedEffect(state) { state.load() }
        // A focused control that goes away, such as an undone frame, takes the focus and the shortcuts with it.
        LaunchedEffect(focused, state.dialog) {
            if (!focused && state.dialog == EditorDialog.NONE) focus.requestFocus()
        }
        LaunchedEffect(state) {
            val tick: (Long) -> Unit = state::onFrame
            while (true) withFrameNanos(tick)
        }
        LaunchedEffect(state.saveStatus) {
            if (state.saveStatus == SaveStatus.SAVED) {
                delay(SAVED_SHOWN_MILLIS)
                state.saveShown()
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(PolyTheme.current.pageSurface)
                .onFocusChanged {
                    focused = it.hasFocus
                    painting = it.isFocused
                }
                .focusRequester(focus)
                .focusable()
                .onPreviewKeyEvent { onHotkey(it, scope) || painting && onSelectionKey(it) }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(editorText("bettercloaks.editor.title"), style = PolyTheme.typography.titleSmall)
            EditorTopBar(
                state,
                onImport = { scope.launch { state.import() } },
                onExport = { scope.launch { state.export() } },
                onSave = { scope.launch { state.save() } },
                onClose = leave,
            )
            Row(Modifier.weight(1f).fillMaxWidth().onPress(focus::requestFocus), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModelPanel(state, Modifier.weight(MODEL_WEIGHT).fillMaxHeight())
                UnfoldedPanel(state, Modifier.weight(1f).fillMaxHeight())
            }
            FramesStrip(state)
        }

        EditorDialogs(
            state,
            onSaveAndLeave = {
                scope.launch { state.saveAndLeave(::dismiss) }
            },
            onLeave = {
                discarded = true
                state.dismissDialog()
                dismiss()
            },
        )
        ToastHost()
    }

    // A disconnect, a death or a server menu takes the screen away without asking about unsaved work.
    override fun onClosed() {
        if (!discarded && !state.unchanged()) kept = state
    }

    private fun onHotkey(event: KeyEvent, scope: CoroutineScope): Boolean {
        if (event.type != KeyEventType.KeyDown || state.document == null || state.dialog != EditorDialog.NONE) return false
        val hotkey = EditorHotkey.of(event) ?: return false
        if (state.reordering) return true
        if (state.typing && (!hotkey.command || hotkey == EditorHotkey.UNDO || hotkey == EditorHotkey.REDO)) return false
        scope.launch(start = CoroutineStart.UNDISPATCHED) { hotkey.action(state) }
        return true
    }

    private fun onSelectionKey(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown || state.selected == null) return false
        when (event.key) {
            Key.DirectionLeft -> state.nudgeSelection(-1, 0)
            Key.DirectionRight -> state.nudgeSelection(1, 0)
            Key.DirectionUp -> state.nudgeSelection(0, -1)
            Key.DirectionDown -> state.nudgeSelection(0, 1)
            Key.Delete, Key.Backspace -> state.eraseSelection()
            else -> return false
        }

        return true
    }

    // Takes the focus from whichever button had it, so the arrow keys move the selection.
    private fun Modifier.onPress(action: () -> Unit) = pointerInput(action) {
        awaitPointerEventScope {
            while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) action()
        }
    }

    companion object {
        private const val MODEL_WEIGHT = 1.8f
        private const val SAVED_SHOWN_MILLIS = 2000L

        /** Unsaved work from an editor that another screen replaced. */
        private var kept: EditorState? = null

        /** Render thread only. Closing it returns to the screen it was opened from. */
        @JvmStatic
        fun open() {
            val restored = kept
            kept = null
            restored?.reopen()
            OneConfigScreens.display(EditorScreen(restored ?: EditorState()))
        }
    }
}
