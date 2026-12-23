@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.theme.PolyTheme

/** The button that takes the design to OptiFine's page, and what went wrong when it couldn't. */
@Composable
fun OpenSiteBar(model: EditorModel, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    val error = model.errorKey
    val label = when {
        model.finishing -> "bettercloaks.optifine.open_again"
        model.draft.mode == EditorMode.BANNER -> "bettercloaks.optifine.copy_and_open"
        else -> "bettercloaks.optifine.open"
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            tr(error ?: "bettercloaks.optifine.open.hint"),
            Modifier.weight(1f),
            color = if (error == null) theme.textColorSecondary else theme.error,
            style = PolyTheme.typography.small,
        )
        TextButton(
            tr(label),
            model::openSite,
            style = if (model.finishing) ControlStyle.Secondary else ControlStyle.Primary,
            enabled = !model.opening && model.draft.siteFields().isNotEmpty(),
        )
    }
}
