@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerColour
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.cardSurface

/** The four colours of a custom cape, each with a picker and the banner colours to start from. */
@Composable
fun CustomColoursEditor(colours: CustomColours, onChange: (CustomColours) -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ColourCard(tr("bettercloaks.optifine.colour.top"), colours.top, { onChange(colours.copy(top = it)) }, enabled)
        ColourCard(tr("bettercloaks.optifine.colour.text"), colours.text, { onChange(colours.copy(text = it)) }, enabled)
        ColourCard(tr("bettercloaks.optifine.colour.bottom"), colours.bottom, { onChange(colours.copy(bottom = it)) }, enabled)
        ColourCard(tr("bettercloaks.optifine.colour.shadow"), colours.shadow, { onChange(colours.copy(shadow = it)) }, enabled)
    }
}

@Composable
private fun ColourCard(label: String, hex: String, onChange: (String) -> Unit, enabled: Boolean) {
    Column(
        Modifier.fillMaxWidth().cardSurface(hoverGlow = false, border = CardBorder.Solid).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HexColourField(label, hex, onChange, enabled = enabled)
        ColourSwatches(
            tr("bettercloaks.optifine.colour.swatches"),
            BannerColour.entries,
            BannerColour.entries.firstOrNull { HexColour.of(it.argb) == hex },
            { if (it != null) onChange(HexColour.of(it.argb)) },
            enabled = enabled,
        )
    }
}
