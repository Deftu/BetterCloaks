@file:OptIn(ExperimentalDesignUiApi::class, ExperimentalOneConfigUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
        Column(Modifier.fillMaxSize().background(PolyTheme.current.pageSurface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("bettercloaks.optifine.title"), Modifier.weight(1f), style = PolyTheme.typography.titleSmall)
                IconButton("close", tr("bettercloaks.optifine.close"), ::dismiss)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PlayerPane(model, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val pane = Modifier.weight(1f).fillMaxWidth()
                    if (model.finishing) FinishPane(model, ::dismiss, pane) else EditorPane(model, pane)
                    OpenSiteBar(model)
                }
            }
        }
        ToastHost()
    }

    override fun onClosed() {
        model.close()
    }

    companion object {
        /** Render thread only. */
        @JvmStatic
        fun open() {
            PatternIcons.loader.retryFailed()
            PresetImage.loader.retryFailed()
            OneConfigScreens.display(OptiFineScreen())
        }
    }
}
