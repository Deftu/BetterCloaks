@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.SegmentedChips

private val WEARS = PreviewWear.entries.toList()

@Composable
fun WearChips(selected: PreviewWear, onSelect: (PreviewWear) -> Unit, modifier: Modifier = Modifier) =
    SegmentedChips(WEARS, selected, onSelect, modifier, label = ::wearName, size = ControlSize.Compact)

@Composable
fun MotionChips(wear: PreviewWear, selected: PreviewMotion, onSelect: (PreviewMotion) -> Unit, modifier: Modifier = Modifier) =
    SegmentedChips(wear.motions, selected, onSelect, modifier, label = ::motionName, size = ControlSize.Compact)

private fun wearName(wear: PreviewWear) = when (wear) {
    PreviewWear.CAPE -> editorText("bettercloaks.editor.wear.cape")
    PreviewWear.ELYTRA -> editorText("bettercloaks.editor.wear.elytra")
}

private fun motionName(motion: PreviewMotion) = when (motion) {
    PreviewMotion.STILL -> editorText("bettercloaks.editor.motion.still")
    PreviewMotion.WALK -> editorText("bettercloaks.editor.motion.walk")
    PreviewMotion.SPRINT -> editorText("bettercloaks.editor.motion.sprint")
    PreviewMotion.WIND -> editorText("bettercloaks.editor.motion.wind")
    PreviewMotion.FLY -> editorText("bettercloaks.editor.motion.fly")
}
