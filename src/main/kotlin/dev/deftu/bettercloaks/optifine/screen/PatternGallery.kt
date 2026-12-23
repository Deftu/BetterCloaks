@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerColour
import dev.deftu.bettercloaks.core.banner.BannerLayer
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.theme.PolyTheme

/** Adds a layer with one click: pick a colour, then a pattern. */
@Composable
fun PatternGallery(onAdd: (BannerLayer) -> Unit, choices: PatternChoices, enabled: Boolean, modifier: Modifier = Modifier) {
    var colour by remember { mutableStateOf(BannerColour.BLACK) }
    val pick = { picked: BannerColour? -> if (picked != null) colour = picked }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("bettercloaks.optifine.banner.gallery"), style = PolyTheme.typography.label)
        ColourSwatches(tr("bettercloaks.optifine.vanilla"), BannerColour.VANILLA, colour, pick, enabled = enabled)
        ColourSwatches(tr("bettercloaks.optifine.optifine_only"), BannerColour.OPTIFINE_ONLY, colour, pick, enabled = enabled)
        PatternTiles(choices, null, { onAdd(BannerLayer(colour, it)) }, enabled = enabled)
    }
}
