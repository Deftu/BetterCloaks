@file:OptIn(ExperimentalDesignUiApi::class, ExperimentalOneConfigUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.ToastHost
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeScreen
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigScreens

/** Designs an OptiFine cape in-game, then hands it over to OptiFine's cape page in the browser. */
class OptiFineScreen private constructor() : OneConfigComposeScreen(renderMode = RenderMode.Continuous) {
    private val model = EditorModel()

    @Composable
    override fun Content() {
        Box(Modifier.fillMaxSize().background(PolyTheme.current.pageSurface).padding(16.dp), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = MAX_WIDTH).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("bettercloaks.optifine.title"), Modifier.weight(1f), style = PolyTheme.typography.titleSmall)
                    IconButton("close", tr("bettercloaks.optifine.close"), ::dismiss)
                }
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    PreviewPane(model, Modifier.width(PREVIEW_WIDTH).fillMaxHeight())
                    val pane = Modifier.weight(1f).fillMaxHeight()
                    if (model.finishing) FinishPane(model, ::dismiss, pane) else EditorPane(model, pane)
                }
            }
        }
        ToastHost()
    }

    override fun onClosed() {
        model.close()
    }

    companion object {
        private val MAX_WIDTH = 860.dp
        private val PREVIEW_WIDTH = 276.dp

        /** Render thread only. */
        @JvmStatic
        fun open() {
            PatternIcons.retryFailed()
            OneConfigScreens.display(OptiFineScreen())
        }
    }
}
