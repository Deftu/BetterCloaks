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
import dev.deftu.bettercloaks.core.editor.CapeDocument
import dev.deftu.bettercloaks.core.editor.CapeImporter
import dev.deftu.bettercloaks.core.editor.ImportFrames
import dev.deftu.bettercloaks.core.editor.ImportOptions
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

private val LABEL_WIDTH = 84.dp

/** Asks where [image] goes. Only what makes a difference for this image and cape is asked. */
@Composable
fun ImportDialog(
    image: ImportedImage,
    document: CapeDocument,
    wear: PreviewWear,
    onImport: (ImportOptions) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val importer = remember(document) { CapeImporter(document) }
    var target by remember(image) { mutableStateOf(if (wear == PreviewWear.ELYTRA) ImportTarget.ELYTRA else ImportTarget.CAPE) }
    var asTexture by remember(image) { mutableStateOf(image.looksLikeTexture) }
    val choices = remember(image, asTexture) { importer.framesFor(image, asTexture) }
    var frames by remember(choices) { mutableStateOf(choices.first()) }
    val replacing = target == ImportTarget.CAPE && asTexture && frames == ImportFrames.REPLACE
    val detailed = remember(image, target, asTexture, frames) { importer.widthFor(image, target, asTexture, frames) }
    var width by remember(detailed) { mutableStateOf(detailed) }
    val surround = remember(image, target) { image.borderColour.takeIf { importer.leavesRoom(image, target) } }
    var fill by remember(image) { mutableStateOf(true) }
    ModalDialog(
        onDismiss,
        modifier,
        title = { DialogTitle(editorText("bettercloaks.editor.import.dialog.title")) },
        buttons = {
            TextButton(editorText("bettercloaks.editor.cancel"), onDismiss, style = ControlStyle.Ghost)
            TextButton(
                editorText("bettercloaks.editor.import"),
                { onImport(ImportOptions(target, asTexture, frames, width, surround.takeIf { fill && !asTexture })) },
                style = ControlStyle.Primary,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Choice(editorText("bettercloaks.editor.import.target"), ImportTarget.entries, target, { target = it }, ::targetName)
            if (image.canBeTexture) {
                Choice(editorText("bettercloaks.editor.import.use"), listOf(true, false), asTexture, { asTexture = it }, ::useName)
            }
            if (target == ImportTarget.CAPE && choices.size > 1) {
                Choice(editorText("bettercloaks.editor.import.frames"), choices, frames, { frames = it }, ::framesName)
            }
            if (detailed > document.width && !replacing) {
                Choice(editorText("bettercloaks.editor.resolution"), listOf(detailed, document.width), width, { width = it }, ::resolutionName)
            }
            if (surround != null && !asTexture) {
                Choice(editorText("bettercloaks.editor.import.surround"), listOf(true, false), fill, { fill = it }, ::surroundName)
            }
            Text(description(image, target, asTexture, frames), color = PolyTheme.current.textColorSecondary)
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

private fun framesName(frames: ImportFrames) = when (frames) {
    ImportFrames.REPLACE -> editorText("bettercloaks.editor.import.frames.replace")
    ImportFrames.CURRENT -> editorText("bettercloaks.editor.import.frames.current")
    ImportFrames.ADD -> editorText("bettercloaks.editor.import.frames.add")
}

private fun resolutionName(width: Int) = editorText("bettercloaks.editor.resolution.option", width, width / 2)

private fun surroundName(fill: Boolean) =
    editorText(if (fill) "bettercloaks.editor.import.surround.fill" else "bettercloaks.editor.import.surround.keep")

private fun description(image: ImportedImage, target: ImportTarget, asTexture: Boolean, frames: ImportFrames): String {
    if (target == ImportTarget.ELYTRA) {
        return editorText(if (asTexture) "bettercloaks.editor.import.elytra.texture" else "bettercloaks.editor.import.elytra.picture")
    }

    return editorText(
        when (frames) {
            ImportFrames.REPLACE -> if (asTexture) "bettercloaks.editor.import.cape.texture" else "bettercloaks.editor.import.cape.animation"
            ImportFrames.CURRENT -> if (asTexture) "bettercloaks.editor.import.cape.texture.current" else "bettercloaks.editor.import.cape.picture"
            ImportFrames.ADD -> when {
                asTexture -> "bettercloaks.editor.import.cape.texture.add"
                image.animated -> "bettercloaks.editor.import.cape.animation.add"
                else -> "bettercloaks.editor.import.cape.picture.add"
            }
        },
    )
}
