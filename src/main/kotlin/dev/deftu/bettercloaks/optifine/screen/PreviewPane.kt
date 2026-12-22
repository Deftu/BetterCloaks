@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.theme.PolyTheme

private val PREVIEW_HEIGHT = 132.dp
private const val PENDING_ALPHA = 0.5f

/** OptiFine's render of the design, and the button that takes it to OptiFine's page. */
@Composable
fun PreviewPane(model: EditorModel, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    val draft = model.draft
    val key = draft.previewKey()
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        val wait = model.previews.delayFor(key)
        if (wait > 0) delay(wait)
        model.previews.request(key)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(PREVIEW_HEIGHT)
                .cardSurface(hoverGlow = false, border = CardBorder.Solid)
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val image = model.preview
            when {
                key != null && model.failedPreview == key -> Text(
                    tr("bettercloaks.optifine.preview.failed"),
                    color = theme.textColorSecondary,
                    style = PolyTheme.typography.small,
                    textAlign = TextAlign.Center,
                )
                image != null -> Image(
                    image,
                    tr("bettercloaks.optifine.preview"),
                    Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    alpha = if (model.previewKey == key) 1f else PENDING_ALPHA,
                    filterQuality = FilterQuality.None,
                )
                else -> ProgressBar(null, Modifier.width(80.dp))
            }
        }

        val label = when {
            model.finishing -> "bettercloaks.optifine.open_again"
            draft.mode == EditorMode.BANNER -> "bettercloaks.optifine.copy_and_open"
            else -> "bettercloaks.optifine.open"
        }
        TextButton(
            tr(label),
            model::openSite,
            style = if (model.finishing) ControlStyle.Secondary else ControlStyle.Primary,
            enabled = !model.opening && draft.siteFields().isNotEmpty(),
            fillWidth = true,
        )
        if (!model.finishing) Text(tr("bettercloaks.optifine.open.hint"), color = theme.textColorSecondary, style = PolyTheme.typography.small)
        model.errorKey?.let { Text(tr(it), color = theme.error, style = PolyTheme.typography.small) }
    }
}
