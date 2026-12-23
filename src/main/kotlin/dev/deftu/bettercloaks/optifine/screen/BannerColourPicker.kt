@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerColour
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.AnchoredPopupButton
import org.polyfrost.design.ui.components.Placement
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.popupSurface

private val SWATCH = 22.dp
private val GRID_WIDTH = ColourSwatchDefaults.rowWidth(8)

/** One of OptiFine's banner colours, or with [allowTransparent] none (a null [colour]). */
@Composable
fun BannerColourPicker(
    colour: BannerColour?,
    onPick: (BannerColour?) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowTransparent: Boolean = false,
) {
    AnchoredPopupButton(
        contentDescription,
        trigger = { _, toggle, triggerModifier ->
            TooltipBox(colourName(colour)) {
                ColourSwatch(colour, SWATCH, selected = false, triggerModifier.clickable(enabled = enabled, onClick = toggle))
            }
        },
        modifier = modifier,
        placement = Placement.BelowStart,
        enabled = enabled,
    ) { close ->
        val pick = { picked: BannerColour? ->
            onPick(picked)
            close()
        }
        val grid = Modifier.width(GRID_WIDTH)
        Column(Modifier.popupSurface().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (allowTransparent) ColourSwatches(tr("bettercloaks.optifine.banner.transparent"), listOf(null), colour, pick, grid)
            ColourSwatches(tr("bettercloaks.optifine.vanilla"), BannerColour.VANILLA, colour, pick, grid)
            ColourSwatches(tr("bettercloaks.optifine.optifine_only"), BannerColour.OPTIFINE_ONLY, colour, pick, grid)
        }
    }
}
