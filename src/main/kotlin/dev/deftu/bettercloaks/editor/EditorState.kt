@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import dev.deftu.bettercloaks.core.editor.CapeClip
import dev.deftu.bettercloaks.core.editor.CapeDocument
import dev.deftu.bettercloaks.core.editor.CapeFace
import dev.deftu.bettercloaks.core.editor.CapeImporter
import dev.deftu.bettercloaks.core.editor.CapePainter
import dev.deftu.bettercloaks.core.editor.CapeSelection
import dev.deftu.bettercloaks.core.editor.CapeTool
import dev.deftu.bettercloaks.core.editor.ImportFrames
import dev.deftu.bettercloaks.core.editor.ImportOptions
import dev.deftu.bettercloaks.core.editor.ImportTarget
import dev.deftu.bettercloaks.core.editor.ImportedImage
import dev.deftu.bettercloaks.core.editor.PixelRect
import dev.deftu.bettercloaks.core.local.LocalCape
import dev.deftu.bettercloaks.core.source.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.StatusTone
import org.polyfrost.design.ui.components.Toasts
import java.io.IOException
import java.nio.file.Path

/**
 * Everything the editor screen edits and shows, used from the render thread. File work runs on
 * [io]. Compose state mirrors the document and only changes when the document does, so a stroke
 * redraws the canvas without recomposing the screen.
 */
class EditorState(private val io: CoroutineDispatcher = Dispatchers.IO) {
    var document by mutableStateOf<CapeDocument?>(null)
        private set
    private var painter: CapePainter? = null
    private var selection: CapeSelection? = null

    /** The selected pixels, or null when nothing is selected. */
    val selected: PixelRect? get() = selection?.visible

    val scene = PreviewScene()
    val textures = EditorTextures()
    val view = CanvasView()

    /** The last frame time, in nanoseconds. Views that read it in their draw redraw every frame. */
    val frame = mutableLongStateOf(0L)

    var tool by mutableStateOf(CapeTool.PENCIL)
        private set
    val colour = mutableIntStateOf(OPAQUE_BLACK)
    val brushSize = mutableIntStateOf(1)
    var mirror by mutableStateOf(false)
        private set
    var mirrorFrontBack by mutableStateOf(false)
        private set
    val recentColours = mutableStateListOf<Int>()
    var autoEdges by mutableStateOf(false)
        private set

    var wear by mutableStateOf(PreviewWear.CAPE)
        private set
    var motion by mutableStateOf(PreviewMotion.STILL)
        private set

    /** How solid the player on the 3D view looks, in percent. */
    val bodyOpacity = mutableIntStateOf(SOLID)
    private var shownBodyOpacity = SOLID
    var animate by mutableStateOf(false)
        private set

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    val frameCount = mutableIntStateOf(1)
    val currentFrame = mutableIntStateOf(0)
    val frameMillis = mutableIntStateOf(LocalCape.DEFAULT_FRAME_MILLIS)
    val width = mutableIntStateOf(LocalCape.WIDTHS[0])

    /** Moves when frames are added, removed, moved or replaced. */
    val frames = mutableIntStateOf(0)

    /** What was copied last, or null before the first copy. */
    private var clip by mutableStateOf<CapeClip?>(null)
    private var clipWear = PreviewWear.CAPE
    val canPaste get() = clip != null

    var saveStatus by mutableStateOf(SaveStatus.IDLE)
        private set
    var dialog by mutableStateOf(EditorDialog.NONE)
    var fileDialogOpen by mutableStateOf(false)
        private set

    /** The image the import dialog asks about. */
    var pendingImport: ImportedImage? = null
        private set
    private var pendingWidth = 0

    private var saved: LocalCape? = null
    private var savedRevision = 0

    // The saved cape exists but couldn't be read, so saving must not replace it.
    private var unreadable = false
    private var syncedRevision = -1
    private val clock = FrameClock()

    /** True while the frame time field has the keyboard. */
    var typing = false

    /** The texel under the pointer, or [Int.MIN_VALUE] when the pointer is off the canvas. */
    var hoverX = Int.MIN_VALUE
    var hoverY = Int.MIN_VALUE

    private val hit = IntArray(2)
    private var modelPainting = false
    private var modelSurface = NOWHERE

    /** True while a frame thumbnail is dragged, when nothing else may change the frames. */
    var reordering = false

    /** Does nothing when a cape is already open, as after the screen was rebuilt or replaced. */
    suspend fun load() {
        if (document != null) return
        val cape = withContext(io) {
            try {
                LocalSource.store.load()
            } catch (_: IOException) {
                unreadable = true
                null
            }
        }
        if (unreadable) Toasts.show(editorText("bettercloaks.editor.load.failed"), StatusTone.Warning)
        val elytra = withContext(io) { DefaultElytra.load() }
        val loaded = if (cape == null) CapeDocument.blank(defaultElytra = elytra) else CapeDocument.from(cape, defaultElytra = elytra)
        // A cape whose edges were drawn by hand keeps them until auto edges is turned on.
        loaded.autoEdges = cape == null || loaded.allEdgesMatchFront()
        autoEdges = loaded.autoEdges
        saved = cape?.let { loaded.toSavedCape() }
        savedRevision = loaded.revision
        painter = CapePainter(loaded).also {
            it.tool = tool
            it.colour = colour.intValue
            it.size = brushSize.intValue
            it.mirror = mirror
            it.mirrorFrontBack = mirrorFrontBack
        }
        selection = CapeSelection(loaded)
        document = loaded
    }

    /** Readies a kept state for a new screen. */
    fun reopen() {
        release()
        modelPainting = false
        typing = false
        dismissDialog()
        Toasts.show(editorText("bettercloaks.editor.restored"), StatusTone.Info)
    }

    fun onFrame(now: Long) {
        val dt = clock.tick(now)
        scene.queue(dt)
        val doc = document
        val painter = painter
        if (doc != null && painter != null) {
            textures.update(doc, painter.stroking, dt)
            scene.show(textures.shown, doc.width)
            scene.skin = textures.skin
            val brush = painter.tool == CapeTool.PENCIL || painter.tool == CapeTool.ERASER
            scene.setHover(hoverX, hoverY, if (brush) painter.size else 1)
            scene.selection = selected
            sync(doc, painter)
        }

        frame.longValue = now
    }

    fun selectTool(value: CapeTool) {
        settle()
        painter?.tool = value
        tool = value
    }

    fun selectColour(argb: Int) {
        painter?.colour = argb
        colour.intValue = argb
    }

    fun selectBrushSize(size: Int) {
        painter?.size = size
        brushSize.intValue = painter?.size ?: size
    }

    fun stepBrushSize(by: Int) = selectBrushSize((brushSize.intValue + by).coerceIn(1, MAX_BRUSH))

    fun toggleMirror() {
        mirror = !mirror
        painter?.mirror = mirror
    }

    fun toggleMirrorFrontBack() {
        mirrorFrontBack = !mirrorFrontBack
        painter?.mirrorFrontBack = mirrorFrontBack
    }

    fun toggleAutoEdges() {
        val doc = document ?: return
        settle()
        doc.autoEdges = !doc.autoEdges
        autoEdges = doc.autoEdges
    }

    fun selectWear(value: PreviewWear) {
        wear = value
        scene.wear = value
        selectMotion(value.orStill(motion))
    }

    fun selectMotion(value: PreviewMotion) {
        motion = value
        scene.motion = value
    }

    fun nextWear() = selectWear(PreviewWear.entries[(wear.ordinal + 1) % PreviewWear.entries.size])

    fun nextMotion() = selectMotion(wear.motions[(motion.ordinal + 1) % wear.motions.size])

    fun resetViews() {
        scene.resetView()
        view.fit()
    }

    /** Hides the body, or brings it back as solid as it was. */
    fun toggleBody() = selectBodyOpacity(if (bodyOpacity.intValue == 0) shownBodyOpacity else 0)

    fun selectBodyOpacity(percent: Int) {
        if (percent > 0) shownBodyOpacity = percent
        bodyOpacity.intValue = percent
        scene.bodyOpacity = percent / SOLID.toFloat()
    }

    fun toggleAnimate() {
        animate = !animate
        textures.animate = animate
    }

    fun applyBanner(overlay: IntArray) {
        dialog = EditorDialog.NONE
        val doc = document ?: return
        settle()
        doc.applyOverlay(overlay)
    }

    /** Uses the tool on the model, or the eraser with [erase]. False when there's nothing to paint at that point. */
    fun pressModel(px: Float, py: Float, erase: Boolean): Boolean {
        if (hitModel(px, py) == null) {
            deselect()
            return false
        }

        press(hit[0], hit[1], erase)
        modelPainting = true
        modelSurface = surface()
        return true
    }

    // A texture-space line between two surfaces of the model would paint across unrelated pixels.
    fun dragModel(px: Float, py: Float) {
        if (!modelPainting) return
        val painter = painter ?: return
        if (hitModel(px, py) == null) {
            if (painter.tool != CapeTool.SELECT) modelSurface = NOWHERE
            return
        }

        val surface = surface()
        if (painter.tool == CapeTool.SELECT) {
            if (surface == modelSurface) selection?.drag(hit[0], hit[1])
            return
        }

        when {
            painter.tool == CapeTool.PICKER -> painter.drag(hit[0], hit[1])
            painter.stroking -> painter.drag(hit[0], hit[1], connect = surface == modelSurface)
        }

        modelSurface = surface
    }

    private fun surface(): Int = document?.layout?.surfaceAt(hit[0], hit[1]) ?: NOWHERE

    fun releaseModel() {
        modelPainting = false
        release()
    }

    fun leaveView() {
        hoverX = Int.MIN_VALUE
        hoverY = Int.MIN_VALUE
    }

    fun hoverModel(px: Float, py: Float) {
        if (hitModel(px, py) == null) {
            leaveView()
        } else {
            hoverX = hit[0]
            hoverY = hit[1]
        }
    }

    private fun hitModel(px: Float, py: Float): CapeFace? {
        val doc = document ?: return null
        // Until then the model is drawn with another skin, or not at all.
        if (textures.skin == null) return null
        if (!scene.hit(px, py, doc.width, doc.height, hit)) return null
        return paintableFace(doc, hit[0], hit[1])
    }

    // With auto edges on, paint on an edge strip would be overwritten by the next derivation.
    private fun paintableFace(doc: CapeDocument, x: Int, y: Int): CapeFace? {
        val face = doc.layout.faceAt(x, y) ?: return null
        if (doc.autoEdges && face in DERIVED_EDGES) return null
        return face
    }

    /** Uses the tool, or the eraser with [erase] until the button is let go. */
    fun press(x: Int, y: Int, erase: Boolean = false) {
        val painter = painter ?: return
        val doc = document ?: return
        if (erase) {
            settle()
            painter.tool = CapeTool.ERASER
        }

        if (doc.autoEdges && painter.tool != CapeTool.PICKER && doc.layout.faceAt(x, y) in DERIVED_EDGES) {
            deselect()
            return
        }

        if (painter.tool == CapeTool.SELECT) {
            selection?.press(x, y)
            return
        }

        painter.press(x, y)
        if (painter.tool == CapeTool.PENCIL || painter.tool == CapeTool.FILL) rememberColour(painter.colour)
    }

    fun drag(x: Int, y: Int) {
        painter?.drag(x, y)
        selection?.drag(x, y)
    }

    fun release() {
        endStroke()
        selection?.release()
    }

    private fun endStroke() {
        painter?.release()
        painter?.tool = tool
    }

    /** False when nothing was selected. */
    fun deselect(): Boolean {
        if (selected == null) return false
        selection?.deselect()
        return true
    }

    fun nudgeSelection(dx: Int, dy: Int) {
        selection?.nudge(dx, dy)
    }

    /** Copies the selection, or the whole cape or elytra when nothing is selected. */
    fun copy() {
        val doc = document ?: return
        val area = selected ?: if (wear == PreviewWear.ELYTRA) doc.layout.rect(CapeFace.ELYTRA) else doc.layout.cape
        clip = CapeClip.copy(doc, area)
        clipWear = wear
        Toasts.show(editorText("bettercloaks.editor.copied"), StatusTone.Info)
    }

    fun paste() = pasteWith { clip, doc -> clip.paste(doc) }

    fun pasteOnAllFrames() = pasteWith { clip, doc ->
        clip.pasteOnAll(doc)
        Toasts.show(editorText("bettercloaks.editor.pastedOnAll", doc.frameCount), StatusTone.Success)
    }

    private inline fun pasteWith(paste: (CapeClip, CapeDocument) -> Unit) {
        val doc = document ?: return
        val copied = clip ?: return
        settle()
        paste(copied, doc)
        selectWear(clipWear)
    }

    fun eraseSelection() {
        selection?.erase()
    }

    /** Ends the stroke and drops the selection, before something else changes the document. */
    private fun settle() {
        modelPainting = false
        endStroke()
        selection?.deselect()
    }

    fun undo() {
        settle()
        document?.undo()
    }

    fun redo() {
        settle()
        document?.redo()
    }

    fun selectFrame(index: Int) {
        settle()
        document?.selectFrame(index)
    }

    fun stepFrame(by: Int) = selectFrame(currentFrame.intValue + by)

    fun addFrame() = frameAction { it.addFrame() }

    fun duplicateFrame() = frameAction { it.duplicateFrame() }

    fun deleteFrame() = frameAction { it.deleteFrame() }

    fun moveFrame(by: Int) = frameAction { it.moveFrame(it.currentFrame, it.currentFrame + by) }

    /** Moves the frame at [from] so it ends up at [to], and selects it. */
    fun moveFrame(from: Int, to: Int) = frameAction { it.moveFrame(from, to) }

    fun selectFrameMillis(millis: Int) {
        settle()
        document?.frameMillis = millis
    }

    fun selectWidth(target: Int) {
        val doc = document ?: return
        if (target == doc.width) return
        if (target < doc.width) {
            pendingWidth = target
            dialog = EditorDialog.SHRINK
        } else {
            resize(target)
        }
    }

    fun confirmShrink() {
        dialog = EditorDialog.NONE
        resize(pendingWidth)
    }

    fun clear() {
        dialog = EditorDialog.NONE
        val doc = document ?: return
        settle()
        doc.clear()
    }

    /** False when the cape could not be written. */
    suspend fun save(): Boolean {
        val doc = document ?: return false
        if (saveStatus == SaveStatus.SAVING) return false
        release()
        val cape = doc.toSavedCape()
        val revision = doc.revision
        saveStatus = SaveStatus.SAVING
        val keepOld = unreadable
        var written = false
        try {
            written = withContext(io) {
                write {
                    if (keepOld) LocalSource.store.setAside()
                    LocalSource.store.save(cape)
                }
            }
        } finally {
            if (!written) saveStatus = SaveStatus.IDLE
        }

        if (!written) {
            Toasts.show(editorText("bettercloaks.editor.save.failed"), StatusTone.Danger)
            return false
        }

        unreadable = false
        saved = cape
        savedRevision = revision
        saveStatus = SaveStatus.SAVED
        return true
    }

    /** Saves, then runs [close] unless the leave prompt was cancelled meanwhile. */
    suspend fun saveAndLeave(close: () -> Unit) {
        snapshotFlow { saveStatus }.first { it != SaveStatus.SAVING }
        if (!unchanged() && !save()) return
        if (dialog != EditorDialog.LEAVE) return
        dismissDialog()
        close()
    }

    fun saveShown() {
        if (saveStatus == SaveStatus.SAVED) saveStatus = SaveStatus.IDLE
    }

    suspend fun export() {
        val doc = document ?: return
        val cape = doc.toLocalCape()
        val path = chooseFile {
            ImageFiles.chooseSave(editorText("bettercloaks.editor.export.title"), editorText("bettercloaks.editor.file.filter"))
        } ?: return
        val written = withContext(io) { write { LocalSource.store.exportPng(cape, path) } }
        if (written) {
            Toasts.show(editorText("bettercloaks.editor.export.done", path.fileName.toString()), StatusTone.Success)
        } else {
            Toasts.show(editorText("bettercloaks.editor.export.failed"), StatusTone.Danger)
        }
    }

    suspend fun import() {
        if (document == null) return
        val path = chooseFile {
            ImageFiles.chooseOpen(editorText("bettercloaks.editor.import.title"), editorText("bettercloaks.editor.file.images"))
        } ?: return
        val image = withContext(io) { ImageFiles.read(path) }
        // Another dialog may have opened meanwhile, such as the one that asks about leaving.
        snapshotFlow { dialog }.first { it == EditorDialog.NONE }
        if (image == null) {
            Toasts.show(editorText("bettercloaks.editor.import.failed"), StatusTone.Danger)
            return
        }

        pendingImport = image
        dialog = EditorDialog.IMPORT
    }

    fun confirmImport(options: ImportOptions) {
        val image = pendingImport
        dismissDialog()
        if (image != null) importImage(image, options)
    }

    fun dismissDialog() {
        dialog = EditorDialog.NONE
        pendingImport = null
    }

    /** Runs [close] now, or asks first when there are changes that aren't saved. */
    fun requestLeave(close: () -> Unit) {
        if (dialog != EditorDialog.NONE) return
        if (unchanged()) close() else dialog = EditorDialog.LEAVE
    }

    private fun importImage(image: ImportedImage, options: ImportOptions) {
        val doc = document ?: return
        settle()
        val before = doc.frameCount
        val frames = if (options.asTexture) image.textureFrames else image.frames.size
        if (!CapeImporter(doc).import(image, options)) {
            Toasts.show(editorText("bettercloaks.editor.import.noElytra"), StatusTone.Warning)
            return
        }

        autoEdges = doc.autoEdges
        selectWear(if (options.target == ImportTarget.ELYTRA) PreviewWear.ELYTRA else PreviewWear.CAPE)
        if (options.target == ImportTarget.ELYTRA) return
        val kept = when (options.frames) {
            ImportFrames.REPLACE -> doc.frameCount
            ImportFrames.CURRENT -> 1
            ImportFrames.ADD -> doc.frameCount - before
        }
        if (frames > kept) {
            Toasts.show(editorText("bettercloaks.editor.import.fewerFrames", kept, frames), StatusTone.Info)
        } else if (options.asTexture && doc.width < minOf(image.textureWidth, LocalCape.WIDTHS.last())) {
            Toasts.show(editorText("bettercloaks.editor.import.smaller", doc.width, doc.height), StatusTone.Info)
        }
    }

    private fun resize(target: Int) {
        val doc = document ?: return
        settle()
        if (!doc.resize(target)) Toasts.show(editorText("bettercloaks.editor.resolution.tooManyFrames"), StatusTone.Warning)
    }

    private inline fun frameAction(action: (CapeDocument) -> Unit) {
        val doc = document ?: return
        settle()
        action(doc)
    }

    private suspend fun chooseFile(choose: () -> Path?): Path? {
        if (fileDialogOpen) return null
        fileDialogOpen = true
        return try {
            withContext(io) { choose() }
        } finally {
            fileDialogOpen = false
        }
    }

    private inline fun write(action: () -> Unit): Boolean = try {
        action()
        true
    } catch (_: IOException) {
        false
    }

    private fun rememberColour(argb: Int) {
        if (recentColours.firstOrNull() == argb) return
        recentColours.remove(argb)
        recentColours.add(0, argb)
        if (recentColours.size > RECENT_COLOURS) recentColours.removeAt(recentColours.size - 1)
    }

    fun unchanged(): Boolean {
        val doc = document ?: return true
        if (doc.revision == savedRevision) return true
        val current = doc.toSavedCape()
        val saved = saved ?: return current.frames.size == 1 && current.isBlank()
        if (saved.width != doc.width || saved.frameMillis != doc.frameMillis || saved.frames.size != doc.frameCount) return false
        for (i in 0 until doc.frameCount) {
            if (!saved.frames[i].contentEquals(current.frames[i])) return false
        }

        return true
    }

    private fun sync(doc: CapeDocument, painter: CapePainter) {
        if (painter.colour != colour.intValue) colour.intValue = painter.colour
        // Ending a stroke adds its undo step without moving the revision.
        if (canUndo != doc.canUndo) canUndo = doc.canUndo
        if (canRedo != doc.canRedo) canRedo = doc.canRedo
        if (doc.revision == syncedRevision) return
        syncedRevision = doc.revision
        if (frameCount.intValue != doc.frameCount) frameCount.intValue = doc.frameCount
        if (currentFrame.intValue != doc.currentFrame) currentFrame.intValue = doc.currentFrame
        if (frameMillis.intValue != doc.frameMillis) frameMillis.intValue = doc.frameMillis
        if (width.intValue != doc.width) width.intValue = doc.width
        if (frames.intValue != textures.structure) frames.intValue = textures.structure
    }

    companion object {
        const val MAX_BRUSH = 16
        private const val OPAQUE_BLACK = 0xFF000000.toInt()
        private const val RECENT_COLOURS = 6
        private const val SOLID = 100
        private const val NOWHERE = -1
        private val DERIVED_EDGES = arrayOf(CapeFace.LEFT, CapeFace.RIGHT, CapeFace.TOP, CapeFace.BOTTOM)
    }
}
