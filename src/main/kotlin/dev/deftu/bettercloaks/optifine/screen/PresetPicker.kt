@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.optifine.CapePreset
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.theme.PolyTheme

private const val COLUMNS = 5
private const val FRONT_SHAPE = 10f / 16f
private val ROWS = CapePreset.entries.chunked(COLUMNS)

/** OptiFine's designs, each shown as the front of its cape. */
@Composable
fun PresetPicker(selected: CapePreset, onPick: (CapePreset) -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) { CapePreset.entries.forEach(PresetImage.loader::request) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in ROWS) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (preset in row) PresetCard(preset, preset == selected, { onPick(preset) }, enabled, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PresetCard(preset: CapePreset, selected: Boolean, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val name = tr(preset.langKey)
    Card(modifier, onClick, name, selected, enabled, PolyTheme.shapes.field, border = CardBorder.Solid, contentPadding = PaddingValues(8.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(FRONT_SHAPE)) {
                PresetImage.loader[preset]?.let {
                    Image(it.front, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None)
                }
            }
            Text(name, style = PolyTheme.typography.label)
        }
    }
}
