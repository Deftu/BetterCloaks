@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.render.FilterQuality
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.NumberField
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.rememberGridReorderState
import org.polyfrost.design.ui.components.reorderAutoScroll
import org.polyfrost.design.ui.components.reorderContainer
import org.polyfrost.design.ui.components.reorderOverlay
import org.polyfrost.design.ui.components.reorderableItem
import org.polyfrost.design.ui.components.transparencyCheckerboard
import org.polyfrost.design.ui.components.withItemMoved
import org.polyfrost.design.ui.theme.PolyTheme

private const val MIN_FRAME_MILLIS = 10f
private const val MAX_FRAME_MILLIS = 5000f
private val THUMBNAIL_WIDTH = 30.dp
private val THUMBNAIL_HEIGHT = 48.dp
private val THUMBNAIL_PADDING = 2.dp
private val THUMBNAIL_SHAPE = RoundedCornerShape(2.dp)

@Composable
fun FramesStrip(state: EditorState, modifier: Modifier = Modifier) {
    val doc = state.document
    val count = state.frameCount.intValue
    val current = state.currentFrame.intValue
    val structure = state.frames.intValue
    // Only the text itself: the field's arrows take the focus too.
    val timeSource = remember { MutableInteractionSource() }
    val typing = timeSource.collectIsFocusedAsState().value
    SideEffect { state.typing = typing }
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            editorText("bettercloaks.editor.frames", current + 1, count),
            color = PolyTheme.current.textColorSecondary,
            style = PolyTheme.typography.label,
        )
        if (doc == null) {
            Spacer(Modifier.weight(1f))
        } else {
            val frames = remember(doc, structure) { List(doc.frameCount) { doc.frame(it) } }
            FrameList(state, frames, current, Modifier.weight(1f))
        }

        val canAdd = doc != null && count < doc.maxFrames
        FrameButton("plus", EditorHotkey.ADD_FRAME, state::addFrame, enabled = canAdd)
        FrameButton("copy-plus", EditorHotkey.DUPLICATE_FRAME, state::duplicateFrame, enabled = canAdd)
        FrameButton("left-arrow", EditorHotkey.MOVE_FRAME_LEFT, { state.moveFrame(-1) }, enabled = current > 0)
        FrameButton("right-arrow", EditorHotkey.MOVE_FRAME_RIGHT, { state.moveFrame(1) }, enabled = current < count - 1)
        FrameButton("trash", EditorHotkey.DELETE_FRAME, state::deleteFrame, enabled = count > 1, danger = true)
        NumberField(
            state.frameMillis.intValue.toFloat(),
            { state.selectFrameMillis(it.toInt()) },
            range = MIN_FRAME_MILLIS..MAX_FRAME_MILLIS,
            step = MIN_FRAME_MILLIS,
            unit = editorText("bettercloaks.editor.frameTime.unit"),
            size = ControlSize.Compact,
            label = editorText("bettercloaks.editor.frameTime"),
            enabled = count > 1,
            interactionSource = timeSource,
        )
    }
}

@Composable
private fun FrameButton(icon: String, hotkey: EditorHotkey, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier, danger: Boolean = false) {
    IconButton(icon, editorText(hotkey.text), onClick, modifier, enabled = enabled, danger = danger, tooltip = hotkey.hint)
}

/** The frames in order; dragging one moves it, as a single undo step once it's dropped. */
@Composable
private fun FrameList(state: EditorState, frames: List<IntArray>, current: Int, modifier: Modifier = Modifier) {
    // Kept after the drop until the document's own order arrives, so the old order never flashes back.
    var dragged by remember(frames) { mutableStateOf<List<IntArray>?>(null) }
    var moving by remember(frames) { mutableStateOf<IntArray?>(null) }
    val shown = dragged ?: frames
    val selected = frames.getOrNull(current)
    val listState = rememberLazyListState()
    val reorder = rememberGridReorderState(
        listState,
        onMove = { from, to ->
            moving = shown.getOrNull(from)
            dragged = shown.withItemMoved(from, to)
        },
        onDragEnd = {
            val from = frames.indexOfFirst { it === moving }
            val to = dragged.orEmpty().indexOfFirst { it === moving }
            if (from == to || from < 0 || to < 0) dragged = null else state.moveFrame(from, to)
        },
        axisLock = true,
    )
    DisposableEffect(state, reorder.isDragging) {
        state.reordering = reorder.isDragging
        onDispose { state.reordering = false }
    }
    LaunchedEffect(current, frames) { if (!reorder.isDragging) listState.reveal(current) }
    Box(modifier.reorderContainer(reorder).reorderAutoScroll(reorder)) {
        LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(shown, key = { _, frame -> frame }) { index, frame ->
                FrameThumbnail(
                    state.textures.thumbnail(frame),
                    frame === selected,
                    { state.selectFrame(index) },
                    index,
                    Modifier.reorderableItem(reorder, frame, index, enabled = shown.size > 1),
                )
            }
        }

        val lifted = shown.indexOfFirst { it === reorder.overlayKey }
        if (lifted >= 0) {
            val frame = shown[lifted]
            FrameThumbnail(state.textures.thumbnail(frame), frame === selected, {}, lifted, Modifier.reorderOverlay(reorder))
        }
    }
}

private suspend fun LazyListState.reveal(index: Int) {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    if (item == null) {
        scrollToItem(index)
        return
    }

    val before = item.offset - layoutInfo.viewportStartOffset
    val after = item.offset + item.size - layoutInfo.viewportEndOffset
    if (before < 0) scrollBy(before.toFloat()) else if (after > 0) scrollBy(after.toFloat())
}

@Composable
private fun FrameThumbnail(bitmap: CapeBitmap?, selected: Boolean, onClick: () -> Unit, index: Int, modifier: Modifier = Modifier) {
    // Sized so the padded inside has the front face's 10 × 16 shape.
    Card(
        modifier.size(THUMBNAIL_WIDTH + THUMBNAIL_PADDING * 2, THUMBNAIL_HEIGHT + THUMBNAIL_PADDING * 2),
        onClick = onClick,
        label = editorText("bettercloaks.editor.frame", index + 1),
        selected = selected,
        shape = PolyTheme.shapes.small,
        hoverGlow = false,
        border = if (selected) CardBorder.Solid else CardBorder.None,
        contentPadding = PaddingValues(THUMBNAIL_PADDING),
    ) {
        Spacer(
            Modifier
                .fillMaxSize()
                .clip(THUMBNAIL_SHAPE)
                .transparencyCheckerboard(4.dp)
                .drawBehind {
                    if (bitmap == null || bitmap.version.intValue == 0) return@drawBehind
                    val image = bitmap.bitmap ?: return@drawBehind
                    val w = size.width
                    val h = size.height
                    drawPoly { it.renderer.image(image, 0f, 0f, w, h, FilterQuality.None) }
                },
        )
    }
}
