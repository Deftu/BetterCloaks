@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerPattern
import dev.deftu.bettercloaks.core.optifine.CapePreset
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SegmentedChips

/** The design: one of OptiFine's presets, four custom colours, or a banner. */
@Composable
fun EditorPane(model: EditorModel, modifier: Modifier = Modifier) {
    val draft = model.draft
    val enabled = !model.opening
    val patterns = remember { PatternChoices({ it != BannerPattern.EMPTY }, PatternIcons::icon, PatternIcons::request) }
    ScrollContainer(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SegmentedChips(EditorMode.entries, draft.mode, { mode -> model.edit { it.copy(mode = mode) } }, label = { tr(it.langKey) }, enabled = enabled)
            when (draft.mode) {
                EditorMode.PRESET -> Presets(draft.preset, { preset -> model.edit { it.copy(preset = preset) } }, enabled)
                EditorMode.CUSTOM -> CustomColoursEditor(draft.custom, { colours -> model.edit { it.copy(custom = colours) } }, enabled)
                EditorMode.BANNER -> BannerEditor(draft.banner, { banner -> model.edit { it.copy(banner = banner) } }, patterns, enabled)
            }
        }
    }
}

@Composable
private fun Presets(selected: CapePreset, onPick: (CapePreset) -> Unit, enabled: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (preset in CapePreset.entries) {
            key(preset) { Chip(tr(preset.langKey), preset == selected, { onPick(preset) }, enabled = enabled) }
        }
    }
}

@Composable
private fun CustomColoursEditor(colours: CustomColours, onChange: (CustomColours) -> Unit, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HexColourField(tr("bettercloaks.optifine.colour.top"), colours.top, { onChange(colours.copy(top = it)) }, enabled = enabled)
        HexColourField(tr("bettercloaks.optifine.colour.text"), colours.text, { onChange(colours.copy(text = it)) }, enabled = enabled)
        HexColourField(tr("bettercloaks.optifine.colour.bottom"), colours.bottom, { onChange(colours.copy(bottom = it)) }, enabled = enabled)
        HexColourField(tr("bettercloaks.optifine.colour.shadow"), colours.shadow, { onChange(colours.copy(shadow = it)) }, enabled = enabled)
    }
}
