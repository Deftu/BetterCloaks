@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerPattern
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.AnchoredPopupButton
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Placement
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.popupSurface
import org.polyfrost.design.ui.theme.PolyTheme

private val TRIGGER_ICON = DpSize(12.dp, 19.dp)
private val TILE = DpSize(30.dp, 48.dp)
private val TILE_GAP = 6.dp
private val GRID_WIDTH = (TILE.width + TILE_GAP) * 8
private val GRID_MAX_HEIGHT = 320.dp

/** Picks a banner layer's pattern from the [choices]. */
@Composable
fun PatternPicker(
    pattern: BannerPattern,
    onPick: (BannerPattern) -> Unit,
    choices: PatternChoices,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    AnchoredPopupButton(
        tr("bettercloaks.optifine.banner.pattern"),
        trigger = { _, toggle, triggerModifier ->
            TextButton(
                patternName(pattern),
                toggle,
                triggerModifier.widthIn(max = 220.dp),
                size = ControlSize.Compact,
                enabled = enabled,
                leading = { PatternIcon(pattern, choices, Modifier.size(TRIGGER_ICON)) },
                labelStyle = PolyTheme.typography.label,
            )
        },
        modifier = modifier,
        placement = Placement.BelowStart,
        enabled = enabled,
    ) { close ->
        val pick = { picked: BannerPattern ->
            onPick(picked)
            close()
        }
        ScrollContainer(modifier = Modifier.popupSurface().heightIn(max = GRID_MAX_HEIGHT).padding(10.dp)) {
            TileGroup(tr("bettercloaks.optifine.vanilla"), choices.vanilla, pattern, choices, pick)
            if (choices.optifineOnly.isNotEmpty()) TileGroup(tr("bettercloaks.optifine.optifine_only"), choices.optifineOnly, pattern, choices, pick)
        }
    }
}

@Composable
private fun TileGroup(
    title: String,
    patterns: List<BannerPattern>,
    selected: BannerPattern,
    choices: PatternChoices,
    onPick: (BannerPattern) -> Unit,
) {
    val theme = PolyTheme.current
    Column {
        Text(title, Modifier.padding(vertical = 4.dp), color = theme.textColorSecondary, style = PolyTheme.typography.small)
        FlowRow(Modifier.width(GRID_WIDTH), horizontalArrangement = Arrangement.spacedBy(TILE_GAP), verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            for (pattern in patterns) {
                key(pattern) {
                    val shape = theme.shapes.small
                    val on = pattern == selected
                    TooltipBox(patternName(pattern)) {
                        Box(
                            Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .size(TILE)
                                .clip(shape)
                                .background(theme.componentBackground, shape)
                                .border(if (on) 2.dp else 1.dp, if (on) theme.accentTextColor else theme.borderColor, shape)
                                .clickable { onPick(pattern) }
                                .padding(3.dp),
                        ) {
                            PatternIcon(pattern, choices, Modifier.size(TILE.width - 6.dp, TILE.height - 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternIcon(pattern: BannerPattern, choices: PatternChoices, modifier: Modifier = Modifier) {
    LaunchedEffect(pattern, choices) { choices.request(pattern) }
    val icon = choices.icon(pattern)
    if (icon == null) {
        Box(modifier.background(PolyTheme.current.chipBackground, PolyTheme.current.shapes.small))
    } else {
        Image(icon, null, modifier, contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None)
    }
}

private fun patternName(pattern: BannerPattern): String {
    val name = tr(pattern.langKey)
    return if (pattern.optifineOnly) tr("bettercloaks.optifine.optifine_only.name", name) else name
}
