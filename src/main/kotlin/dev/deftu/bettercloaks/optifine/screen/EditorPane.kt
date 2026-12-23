@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerPattern
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SegmentedChips

/** The design: one of OptiFine's presets, four custom colours, or a banner. */
@Composable
fun EditorPane(model: EditorModel, modifier: Modifier = Modifier) {
    val draft = model.draft
    val enabled = !model.opening
    val patterns = remember { PatternChoices({ it != BannerPattern.EMPTY }, PatternIcons.loader::get, PatternIcons.loader::request) }
    ScrollContainer(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SegmentedChips(EditorMode.entries, draft.mode, { mode -> model.edit { it.copy(mode = mode) } }, label = { tr(it.langKey) }, enabled = enabled)
            when (draft.mode) {
                EditorMode.PRESET -> PresetPicker(draft.preset, { preset -> model.edit { it.copy(preset = preset) } }, enabled)
                EditorMode.CUSTOM -> CustomColoursEditor(draft.custom, { colours -> model.edit { it.copy(custom = colours) } }, enabled)
                EditorMode.BANNER -> {
                    val edit = { banner: BannerDraft -> model.edit { it.copy(banner = banner) } }
                    BannerEditor(draft.banner, edit, patterns, enabled)
                    PatternGallery({ edit(draft.banner.withLayerAdded(it)) }, patterns, enabled && draft.banner.canAddLayer)
                }
            }
        }
    }
}
