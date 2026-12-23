@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerColour
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.transparencyCheckerboard
import org.polyfrost.design.ui.theme.PolyTheme

internal object ColourSwatchDefaults {
    val SIZE = 20.dp
    val GAP = 6.dp

    fun rowWidth(swatches: Int): Dp = (SIZE + GAP) * swatches
}

/** Banner colours to pick from. A null one is transparent. */
@Composable
fun ColourSwatches(
    title: String,
    colours: List<BannerColour?>,
    selected: BannerColour?,
    onPick: (BannerColour?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val gap = Arrangement.spacedBy(ColourSwatchDefaults.GAP)
    Column(modifier, verticalArrangement = gap) {
        Text(title, color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.small)
        FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
            for (colour in colours) {
                key(colour) {
                    val name = colourName(colour)
                    TooltipBox(name) {
                        ColourSwatch(
                            colour,
                            ColourSwatchDefaults.SIZE,
                            colour == selected,
                            Modifier.semantics { contentDescription = name }.clickable(enabled = enabled) { onPick(colour) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ColourSwatch(colour: BannerColour?, size: Dp, selected: Boolean, modifier: Modifier = Modifier) {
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

internal fun colourName(colour: BannerColour?): String {
    if (colour == null) return tr("bettercloaks.optifine.banner.transparent")
    val name = tr(colour.langKey)
    return if (colour.optifineOnly) tr("bettercloaks.optifine.optifine_only.name", name) else name
}
