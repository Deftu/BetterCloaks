@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ColorSwatchButton
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.theme.PolyTheme

private const val HEX_FIELD_LENGTH = 7

/** A labelled colour: a picker swatch plus a hex field. [hex] and [onChange] use [HexColour] digits. */
@Composable
fun HexColourField(label: String, hex: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var typed by remember { mutableStateOf(hex) }
    LaunchedEffect(hex) { if (HexColour.normalize(typed) != hex) typed = hex }

    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.width(96.dp), color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.label)
        ColorSwatchButton(
            Color(HexColour.toArgb(hex)),
            { colour -> onChange(HexColour.of(colour.toArgb())) },
            hasAlpha = false,
            enabled = enabled,
        )
        TextField(
            typed,
            { text ->
                typed = text
                HexColour.normalize(text)?.let(onChange)
            },
            Modifier.width(96.dp),
            enabled = enabled,
            invalid = HexColour.normalize(typed) == null,
            size = ControlSize.Compact,
            maxLength = HEX_FIELD_LENGTH,
        )
    }
}
