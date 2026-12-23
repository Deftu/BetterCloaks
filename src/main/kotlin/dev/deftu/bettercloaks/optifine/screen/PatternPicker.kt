@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerPattern
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.AnchoredPopupButton
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Placement
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.popupSurface
import org.polyfrost.design.ui.theme.PolyTheme

private val TRIGGER_ICON = DpSize(12.dp, 19.dp)
private val GRID_WIDTH = PatternTileDefaults.rowWidth(8)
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
            PatternTiles(choices, pattern, pick, Modifier.width(GRID_WIDTH))
        }
    }
}
