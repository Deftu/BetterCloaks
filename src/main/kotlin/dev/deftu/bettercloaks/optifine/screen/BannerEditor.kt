@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.banner.BannerCode
import dev.deftu.bettercloaks.core.banner.BannerCodec
import dev.deftu.bettercloaks.core.banner.BannerVAlign
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Icon
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.ReorderState
import org.polyfrost.design.ui.components.SegmentedChips
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.components.rememberReorderState
import org.polyfrost.design.ui.components.reorderHandle
import org.polyfrost.design.ui.components.reorderItem
import org.polyfrost.design.ui.theme.PolyTheme
import kotlin.math.roundToInt

private val ROW_HEIGHT = 36.dp
private val ROW_SPACING = 6.dp
// Room past the longest valid code, so a pasted code that is too long shows its error instead of being cut.
private const val MAX_CODE_LENGTH = 64

/** Base colour, layer list, banner code, fill colours and alignment of a banner cape. */
@Composable
fun BannerEditor(
    banner: BannerDraft,
    onChange: (BannerDraft) -> Unit,
    patterns: PatternChoices,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = PolyTheme.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("bettercloaks.optifine.banner.base"), Modifier.width(96.dp), color = theme.textColorSecondary, style = PolyTheme.typography.label)
            BannerColourPicker(
                banner.base,
                { onChange(banner.copy(base = it)) },
                tr("bettercloaks.optifine.banner.base"),
                enabled = enabled,
                allowTransparent = true,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("bettercloaks.optifine.banner.layers", banner.layers.size, BannerCode.MAX_LAYERS),
                Modifier.weight(1f),
                style = PolyTheme.typography.label,
            )
            TextButton(
                tr("bettercloaks.optifine.banner.add"),
                { onChange(banner.withLayerAdded()) },
                size = ControlSize.Compact,
                enabled = enabled && banner.canAddLayer,
                leading = { Icon("plus", null, Modifier.size(14.dp)) },
            )
        }
        if (banner.layers.isEmpty()) {
            Text(tr("bettercloaks.optifine.banner.empty"), color = theme.textColorSecondary, style = PolyTheme.typography.small)
        } else {
            LayerList(banner, onChange, patterns, enabled)
            Text(tr("bettercloaks.optifine.banner.layers.hint"), color = theme.textColorSecondary, style = PolyTheme.typography.small)
        }

        CodeField(banner, onChange, enabled)

        HexColourField(tr("bettercloaks.optifine.banner.fill_top"), banner.top, { onChange(banner.copy(top = it)) }, enabled = enabled)
        HexColourField(tr("bettercloaks.optifine.banner.fill_bottom"), banner.bottom, { onChange(banner.copy(bottom = it)) }, enabled = enabled)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("bettercloaks.optifine.banner.align"), Modifier.width(96.dp), color = theme.textColorSecondary, style = PolyTheme.typography.label)
            SegmentedChips(
                BannerVAlign.entries,
                banner.valign,
                { onChange(banner.copy(valign = it)) },
                label = { tr(it.langKey) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun LayerList(banner: BannerDraft, onChange: (BannerDraft) -> Unit, patterns: PatternChoices, enabled: Boolean) {
    var dragged by remember { mutableStateOf<BannerDraft?>(null) }
    val shown = (dragged ?: banner).layers
    val reorder = rememberReorderState(
        Orientation.Vertical,
        { from, to -> (dragged ?: banner).withLayerMoved(from, to)?.let { dragged = it } },
        {
            dragged?.let(onChange)
            dragged = null
        },
    )

    val stridePx = with(LocalDensity.current) { (ROW_HEIGHT + ROW_SPACING).toPx() }
    Box(Modifier.fillMaxWidth().height(ROW_HEIGHT * shown.size + ROW_SPACING * (shown.size - 1))) {
        shown.forEachIndexed { index, layer ->
            key(layer.id) {
                val baseOffset = index * stridePx
                val dragging = reorder.draggingKey == layer.id
                val shownOffset = Motion.animateFloatAsState(baseOffset, if (dragging) snap() else spring(), "bannerLayerOffset")
                LayerRow(
                    index,
                    layer,
                    banner,
                    onChange,
                    patterns,
                    reorder,
                    enabled,
                    Modifier
                        .offset { IntOffset(0, baseOffset.roundToInt()) }
                        .reorderItem(reorder, layer.id, index, false)
                        .graphicsLayer { translationY = shownOffset.value - baseOffset },
                )
            }
        }
    }
}

@Composable
private fun LayerRow(
    index: Int,
    layer: DraftLayer,
    banner: BannerDraft,
    onChange: (BannerDraft) -> Unit,
    patterns: PatternChoices,
    reorder: ReorderState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = PolyTheme.current
    val name = tr("bettercloaks.optifine.banner.layer", index + 1)
    Row(
        modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .cardSurface(PolyTheme.shapes.field, hoverGlow = false, border = CardBorder.Solid)
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text((index + 1).toString(), Modifier.width(16.dp), color = theme.textColorSecondary, style = PolyTheme.typography.label)
        Icon(
            "dots-grid",
            tr("bettercloaks.optifine.banner.drag"),
            Modifier
                .size(16.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .reorderHandle(reorder, layer.id, enabled),
            tint = theme.textColorSecondary,
        )
        BannerColourPicker(
            layer.layer.colour,
            { picked -> if (picked != null) onChange(banner.withLayer(layer.id, layer.layer.copy(colour = picked))) },
            tr("bettercloaks.optifine.banner.colour.of", name),
            enabled = enabled,
        )
        PatternPicker(
            layer.layer.pattern,
            { onChange(banner.withLayer(layer.id, layer.layer.copy(pattern = it))) },
            patterns,
            enabled = enabled,
        )
        Spacer(Modifier.weight(1f))
        IconButton(
            "close",
            tr("bettercloaks.optifine.banner.remove.of", name),
            { onChange(banner.withLayerRemoved(layer.id)) },
            enabled = enabled,
            size = ControlSize.Compact,
            tooltip = tr("bettercloaks.optifine.banner.remove"),
        )
    }
}

@Composable
private fun CodeField(banner: BannerDraft, onChange: (BannerDraft) -> Unit, enabled: Boolean) {
    val code = banner.code
    var typed by remember { mutableStateOf(code) }
    LaunchedEffect(code) { typed = code }
    val error = BannerCodec.check(typed)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("bettercloaks.optifine.banner.code"), Modifier.width(96.dp), color = PolyTheme.current.textColorSecondary, style = PolyTheme.typography.label)
            TextField(
                typed,
                { text ->
                    typed = text
                    BannerCodec.decode(text)?.let { onChange(banner.withBanner(it)) }
                },
                Modifier.weight(1f),
                enabled = enabled,
                invalid = error != null,
                size = ControlSize.Compact,
                maxLength = MAX_CODE_LENGTH,
            )
        }
        if (error != null) {
            Text(tr(error.langKey), Modifier.padding(start = 104.dp), color = PolyTheme.current.error, style = PolyTheme.typography.small)
        }
    }
}
