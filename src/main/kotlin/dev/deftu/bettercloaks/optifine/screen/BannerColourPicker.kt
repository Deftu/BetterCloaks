@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerColour
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.AnchoredPopupButton
import org.polyfrost.design.ui.components.Placement
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.popupSurface
import org.polyfrost.design.ui.components.transparencyCheckerboard
import org.polyfrost.design.ui.theme.PolyTheme

private val SWATCH = 22.dp
private val GRID_SWATCH = 20.dp
private val GRID_WIDTH = (GRID_SWATCH + 6.dp) * 8
private val VANILLA = BannerColour.entries.filter { !it.optifineOnly }
private val OPTIFINE_ONLY = BannerColour.entries.filter { it.optifineOnly }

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
                Swatch(colour, SWATCH, selected = false, triggerModifier.clickable(enabled = enabled, onClick = toggle))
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
        Column(Modifier.popupSurface().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (allowTransparent) SwatchGroup(tr("bettercloaks.optifine.banner.transparent"), listOf(null), colour, pick)
            SwatchGroup(tr("bettercloaks.optifine.vanilla"), VANILLA, colour, pick)
            SwatchGroup(tr("bettercloaks.optifine.optifine_only"), OPTIFINE_ONLY, colour, pick)
        }
    }
}

@Composable
private fun SwatchGroup(title: String, colours: List<BannerColour?>, selected: BannerColour?, onPick: (BannerColour?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.small)
        FlowRow(Modifier.width(GRID_WIDTH), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (colour in colours) {
                key(colour) {
                    TooltipBox(colourName(colour)) {
                        Swatch(colour, GRID_SWATCH, colour == selected, Modifier.clickable { onPick(colour) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(colour: BannerColour?, size: Dp, selected: Boolean, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    val shape = theme.shapes.small
    val fill = if (colour == null) Modifier.transparencyCheckerboard() else Modifier.background(Color(colour.argb), shape)
    Box(
        modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .size(size)
            .clip(shape)
            .then(fill)
            .border(if (selected) 2.dp else 1.dp, if (selected) theme.accentTextColor else theme.borderColor, shape),
    )
}

private fun colourName(colour: BannerColour?): String {
    if (colour == null) return tr("bettercloaks.optifine.banner.transparent")
    val name = tr(colour.langKey)
    return if (colour.optifineOnly) tr("bettercloaks.optifine.optifine_only.name", name) else name
}
