@file:OptIn(ExperimentalDesignUiApi::class, ExperimentalOneConfigUiApi::class)

package dev.deftu.bettercloaks.config

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.deftu.bettercloaks.core.source.CapeSources
import dev.deftu.bettercloaks.core.source.LocalSource
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.Icon
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.ReorderState
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.components.rememberReorderState
import org.polyfrost.design.ui.components.reorderHandle
import org.polyfrost.design.ui.components.reorderItem
import org.polyfrost.design.ui.components.withItemMoved
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.config.collectAsState
import kotlin.math.roundToInt

private val RowHeight = 34.dp
private val RowSpacing = 8.dp

@Composable
fun CapeSourcesOption(prop: Property<*>, modifier: Modifier = Modifier) {
    // The sources option is declared with Array<String>, so this is the property's own type.
    @Suppress("UNCHECKED_CAST")
    val property = prop as Property<Array<String>>
    val stored by property.collectAsState()
    val saved = remember(stored) { knownLabels(stored) }
    val inUse = remember(saved) { saved.filter { it in CapeSources.available() } }
    var dragged by remember { mutableStateOf<List<String>?>(null) }
    val active = dragged ?: inUse
    val unused = remember(active) { CapeSources.available().filter { it !in active } }

    fun commit(labels: List<String>) {
        property.set(CapeSources.merge(labels, saved).toTypedArray())
    }

    val reorder = rememberReorderState(
        Orientation.Vertical,
        { from, to -> (dragged ?: inUse).withItemMoved(from, to)?.let { dragged = it } },
        {
            dragged?.let(::commit)
            dragged = null
        },
    )

    val theme = PolyTheme.current
    val containerShape = theme.modCardShape

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .background(theme.componentBackground, containerShape)
                .border(1.dp, theme.borderColor, containerShape)
                .padding(8.dp),
        ) {
            if (active.isEmpty()) {
                EmptyState(
                    text("bettercloaks.config.sources.empty"),
                    Modifier.fillMaxWidth(),
                    icon = "eye-off",
                    text = text("bettercloaks.config.sources.empty.description"),
                )
            } else {
                SourceRows(active, reorder, onRemove = { label -> commit(active - label) })
            }
        }

        if (active.isNotEmpty() && CapeSources.MOJANG_LABEL !in active) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon("info", null, Modifier.size(14.dp), tint = theme.textColorSecondary)
                Text(
                    text("bettercloaks.config.sources.vanillaHidden"),
                    color = theme.textColorSecondary,
                    style = PolyTheme.typography.small,
                )
            }
        }

        if (unused.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text("bettercloaks.config.sources.add"), color = theme.textColorSecondary, style = PolyTheme.typography.label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (label in unused) {
                        key(label) {
                            Chip(
                                displayName(label),
                                selected = false,
                                onClick = { commit(active + label) },
                                icon = "plus",
                                size = ControlSize.Compact,
                                contentDescription = text("bettercloaks.config.sources.add.source", displayName(label)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceRows(labels: List<String>, reorder: ReorderState, onRemove: (String) -> Unit) {
    val theme = PolyTheme.current
    val rowShape = PolyTheme.shapes.field
    val stridePx = with(LocalDensity.current) { (RowHeight + RowSpacing).toPx() }

    Box(Modifier.fillMaxWidth().height(RowHeight * labels.size + RowSpacing * (labels.size - 1))) {
        labels.forEachIndexed { index, label ->
            key(label) {
                val dragging = reorder.draggingKey == label
                val baseOffset = index * stridePx
                val shownOffset = Motion.animateFloatAsState(baseOffset, if (dragging) snap() else spring(), "capeSourceOffset")
                val contentColor = if (dragging) theme.textColor else theme.textColorSecondary

                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .offset { IntOffset(0, baseOffset.roundToInt()) }
                        .reorderItem(reorder, label, index, false)
                        .graphicsLayer { translationY = shownOffset.value - baseOffset }
                        .cardSurface(rowShape, hoverGlow = false, border = CardBorder.Solid)
                        .padding(start = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        (index + 1).toString(),
                        Modifier.width(14.dp),
                        color = contentColor,
                        style = PolyTheme.typography.label,
                    )
                    Icon(
                        "dots-grid",
                        text("bettercloaks.config.sources.drag"),
                        Modifier
                            .size(16.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .reorderHandle(reorder, label),
                        tint = contentColor,
                    )
                    Text(
                        displayName(label),
                        Modifier.weight(1f),
                        color = theme.textColor,
                        style = PolyTheme.typography.body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(
                        "close",
                        text("bettercloaks.config.sources.remove.source", displayName(label)),
                        { onRemove(label) },
                        size = ControlSize.Compact,
                        tooltip = text("bettercloaks.config.sources.remove"),
                    )
                }
            }
        }
    }
}

private fun knownLabels(value: Any?): List<String> {
    val raw = when (value) {
        is Array<*> -> value.asList()
        is List<*> -> value
        else -> emptyList()
    }

    return raw.filterIsInstance<String>().filter { it in CapeSources.LABELS }.distinct()
}

// The other sources are brand names, which stay the same in every language.
private fun displayName(label: String) = if (label == LocalSource.label) text("bettercloaks.source.local") else label

private fun text(key: String, vararg args: Any?): String = Platform.i18n().translateString(key, *args)
