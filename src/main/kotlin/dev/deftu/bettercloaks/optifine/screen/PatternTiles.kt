@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerPattern
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.theme.PolyTheme

internal object PatternTileDefaults {
    val SIZE = DpSize(30.dp, 48.dp)
    val GAP = 6.dp

    fun rowWidth(tiles: Int): Dp = (SIZE.width + GAP) * tiles
}

/** Every pattern in [choices] as a tile, Minecraft's own first. */
@Composable
fun PatternTiles(choices: PatternChoices, selected: BannerPattern?, onPick: (BannerPattern) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Column(modifier) {
        TileGroup(tr("bettercloaks.optifine.vanilla"), choices.vanilla, selected, choices, onPick, enabled)
        if (choices.optifineOnly.isNotEmpty()) TileGroup(tr("bettercloaks.optifine.optifine_only"), choices.optifineOnly, selected, choices, onPick, enabled)
    }
}

@Composable
private fun ColumnScope.TileGroup(
    title: String,
    patterns: List<BannerPattern>,
    selected: BannerPattern?,
    choices: PatternChoices,
    onPick: (BannerPattern) -> Unit,
    enabled: Boolean,
) {
    val gap = Arrangement.spacedBy(PatternTileDefaults.GAP)
    Text(title, Modifier.padding(vertical = 4.dp), color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.small)
    FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
        for (pattern in patterns) {
            key(pattern) { Tile(pattern, pattern == selected, choices, { onPick(pattern) }, enabled) }
        }
    }
}

@Composable
private fun Tile(pattern: BannerPattern, selected: Boolean, choices: PatternChoices, onClick: () -> Unit, enabled: Boolean) {
    val theme = PolyTheme.current
    val shape = theme.shapes.small
    val name = patternName(pattern)
    TooltipBox(name) {
        PatternIcon(
            pattern,
            choices,
            Modifier
                .pointerHoverIcon(PointerIcon.Hand)
                .size(PatternTileDefaults.SIZE)
                .clip(shape)
                .background(theme.componentBackground, shape)
                .border(if (selected) 2.dp else 1.dp, if (selected) theme.accentTextColor else theme.borderColor, shape)
                .semantics { contentDescription = name }
                .clickable(enabled = enabled, onClick = onClick)
                .padding(3.dp),
        )
    }
}

@Composable
internal fun PatternIcon(pattern: BannerPattern, choices: PatternChoices, modifier: Modifier = Modifier) {
    LaunchedEffect(pattern, choices) { choices.request(pattern) }
    val icon = choices.icon(pattern)
    if (icon == null) {
        Box(modifier.background(PolyTheme.current.chipBackground, PolyTheme.current.shapes.small))
    } else {
        Image(icon, null, modifier, contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None)
    }
}

internal fun patternName(pattern: BannerPattern): String {
    val name = tr(pattern.langKey)
    return if (pattern.optifineOnly) tr("bettercloaks.optifine.optifine_only.name", name) else name
}
