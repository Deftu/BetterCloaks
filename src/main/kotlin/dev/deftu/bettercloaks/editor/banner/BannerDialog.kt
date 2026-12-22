@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor.banner

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerCode
import dev.deftu.bettercloaks.core.banner.BannerColour
import dev.deftu.bettercloaks.core.banner.BannerDesign
import dev.deftu.bettercloaks.core.banner.BannerMask
import dev.deftu.bettercloaks.core.banner.BannerPattern
import dev.deftu.bettercloaks.core.banner.BannerRaster
import dev.deftu.bettercloaks.core.banner.BannerVAlign
import dev.deftu.bettercloaks.editor.BitmapLineage
import dev.deftu.bettercloaks.editor.editorText
import dev.deftu.bettercloaks.optifine.screen.BannerDraft
import dev.deftu.bettercloaks.optifine.screen.BannerEditor
import dev.deftu.bettercloaks.optifine.screen.HexColour
import dev.deftu.bettercloaks.optifine.screen.PatternChoices
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.theme.PolyTheme

private val DIALOG_WIDTH = 780.dp
private val PREVIEW_WIDTH = 276.dp
private val PREVIEW_HEIGHT = 220.dp
private val LOADING_HEIGHT = 160.dp
private const val RGB = 0xFFFFFF

/**
 * Builds a banner cape and hands it to [onApply] as an ARGB overlay `textureWidth × textureWidth / 2`
 * wide, alpha 0 where the banner cape paints nothing. Laid out like OptiFine's banner capes, the
 * right elytra wing included. The design is kept for the rest of the game session.
 */
@Composable
fun BannerDialog(textureWidth: Int, onApply: (overlay: IntArray) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) { LocalPatterns.refresh() }
    val masks = LocalPatterns.masks
    var draft by remember { mutableStateOf(LastBanner.draft) }
    val choices = remember(masks) { PatternChoices(LocalPatterns::offered, LocalPatterns::icon) {} }

    ModalDialog(
        onDismiss,
        modifier,
        width = DIALOG_WIDTH,
        title = { DialogTitle(editorText("bettercloaks.editor.banner.title")) },
        buttons = {
            TextButton(editorText("bettercloaks.editor.cancel"), onDismiss, style = ControlStyle.Ghost)
            TextButton(
                editorText("bettercloaks.editor.banner.apply"),
                { if (masks != null) onApply(BannerRaster.render(design(draft), masks::get, textureWidth)) },
                style = ControlStyle.Primary,
                enabled = masks != null,
            )
        },
        scrollBody = false,
    ) {
        if (masks == null) {
            Box(Modifier.fillMaxWidth().height(LOADING_HEIGHT), contentAlignment = Alignment.Center) {
                ProgressBar(null, Modifier.width(80.dp))
            }
        } else {
            Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.width(PREVIEW_WIDTH), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Preview(draft, masks)
                    val theme = PolyTheme.current
                    Text(editorText("bettercloaks.editor.banner.hint"), color = theme.textColorSecondary, style = PolyTheme.typography.small)
                    if (draft.layers.any { !it.layer.isEmpty && !choices.offers(it.layer.pattern) }) {
                        Text(editorText("bettercloaks.editor.banner.missing"), color = theme.error, style = PolyTheme.typography.small)
                    }
                }
                ScrollContainer(modifier = Modifier.weight(1f)) {
                    BannerEditor(
                        draft,
                        { changed ->
                            draft = changed
                            LastBanner.draft = changed
                        },
                        choices,
                        enabled = true,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Preview(draft: BannerDraft, masks: Map<BannerPattern, ByteArray>) {
    val lineage = remember { Any() }
    val design = design(draft)
    val image = remember(design, masks) { render(design, masks, lineage) }
    Box(
        Modifier
            .size(PREVIEW_WIDTH, PREVIEW_HEIGHT)
            .cardSurface(hoverGlow = false, border = CardBorder.Solid)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            image,
            editorText("bettercloaks.editor.banner.preview"),
            Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
        )
    }
}

private fun render(design: BannerDesign, masks: Map<BannerPattern, ByteArray>, lineage: Any): ImageBitmap {
    val flag = IntArray(BannerMask.SIZE)
    val cape = IntArray(BannerRaster.WIDTH * BannerRaster.HEIGHT)
    BannerRaster.drawFlag(design.code, masks::get, flag)
    BannerRaster.drawCape(flag, design.valign, design.top, design.bottom, cape)
    // Only the front: the rest of the sheet is fill colours and a copy of the flag on the elytra.
    val w = BannerRaster.FRONT_WIDTH
    val h = BannerRaster.FRONT_HEIGHT
    val bytes = ByteArray(w * h * 4)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val c = cape[(BannerRaster.FRONT_Y + y) * BannerRaster.WIDTH + BannerRaster.FRONT_X + x]
            val o = (y * w + x) * 4
            bytes[o] = (c shr 16).toByte()
            bytes[o + 1] = (c shr 8).toByte()
            bytes[o + 2] = c.toByte()
            bytes[o + 3] = (c ushr 24).toByte()
        }
    }

    val bitmap = PolyBitmap(w, h, bytes)
    BitmapLineage.tag(bitmap, lineage)
    return bitmap.asComposeImageBitmap()
}

private fun design(draft: BannerDraft): BannerDesign = BannerDesign(
    BannerCode(draft.base, draft.layers.map { it.layer }),
    draft.valign,
    HexColour.toArgb(draft.top) and RGB,
    HexColour.toArgb(draft.bottom) and RGB,
)

private fun PatternChoices.offers(pattern: BannerPattern): Boolean = pattern in vanilla || pattern in optifineOnly

/** The design of the last banner dialog, kept for the game session. Client thread only. */
private object LastBanner {
    private val WHITE = HexColour.of(BannerColour.WHITE.argb)

    var draft: BannerDraft = BannerDraft.of("pa", WHITE, WHITE, BannerVAlign.SCALE)
}
