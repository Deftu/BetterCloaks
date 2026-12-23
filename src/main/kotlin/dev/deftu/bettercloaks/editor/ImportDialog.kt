@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.editor.ImportTarget
import dev.deftu.bettercloaks.core.editor.ImportedImage
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.SegmentedChips
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.theme.PolyTheme

private val LABEL_WIDTH = 72.dp

/** Asks where [image] goes. It can only be used as a texture when it's shaped like one. */
@Composable
fun ImportDialog(image: ImportedImage, wear: PreviewWear, onImport: (ImportTarget, Boolean) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    var target by remember(image) { mutableStateOf(if (wear == PreviewWear.ELYTRA) ImportTarget.ELYTRA else ImportTarget.CAPE) }
    var asTexture by remember(image) { mutableStateOf(image.looksLikeTexture) }
    ModalDialog(
        onDismiss,
        modifier,
        title = { DialogTitle(editorText("bettercloaks.editor.import.dialog.title")) },
        buttons = {
            TextButton(editorText("bettercloaks.editor.cancel"), onDismiss, style = ControlStyle.Ghost)
            TextButton(editorText("bettercloaks.editor.import"), { onImport(target, asTexture) }, style = ControlStyle.Primary)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Choice(editorText("bettercloaks.editor.import.target"), ImportTarget.entries, target, { target = it }, ::targetName)
            if (image.canBeTexture) {
                Choice(editorText("bettercloaks.editor.import.use"), listOf(true, false), asTexture, { asTexture = it }, ::useName)
            }
            Text(description(image, target, asTexture), color = PolyTheme.current.textColorSecondary)
        }
    }
}

@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, onSelect: (T) -> Unit, label: (T) -> String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.width(LABEL_WIDTH), color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.label)
        SegmentedChips(options, selected, onSelect, label = label)
    }
}

private fun targetName(target: ImportTarget) = when (target) {
    ImportTarget.CAPE -> editorText("bettercloaks.editor.wear.cape")
    ImportTarget.ELYTRA -> editorText("bettercloaks.editor.wear.elytra")
}

private fun useName(asTexture: Boolean) =
    editorText(if (asTexture) "bettercloaks.editor.import.use.texture" else "bettercloaks.editor.import.use.picture")

private fun description(image: ImportedImage, target: ImportTarget, asTexture: Boolean) = editorText(
    when {
        target == ImportTarget.ELYTRA && asTexture -> "bettercloaks.editor.import.elytra.texture"
        target == ImportTarget.ELYTRA -> "bettercloaks.editor.import.elytra.picture"
        asTexture -> "bettercloaks.editor.import.cape.texture"
        image.animated -> "bettercloaks.editor.import.cape.animation"
        else -> "bettercloaks.editor.import.cape.picture"
    },
)
