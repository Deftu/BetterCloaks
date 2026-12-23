package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds

/** The player wearing the cape, to paint on. */
@Composable
fun CapePreview(state: EditorState, modifier: Modifier = Modifier) {
    val gestures = remember(state) { ModelGestures(state) }
    PlayerPreview(state.scene, state.textures, state.frame::longValue, modifier.clipToBounds().viewInput(gestures))
}
