package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import dev.deftu.bettercloaks.optifine.JoinResult
import dev.deftu.bettercloaks.optifine.OptiFineEditor
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper

/** The OptiFine editor's state. Client thread only. */
class EditorModel {
    var draft: CapeDraft by mutableStateOf(lastDraft)
        private set

    /** The page has been opened, and the screen lists what to fill in on it. */
    var finishing: Boolean by mutableStateOf(false)
        private set

    var opening: Boolean by mutableStateOf(false)
        private set

    /** A lang key when the page could not be opened. */
    var errorKey: String? by mutableStateOf(null)
        private set

    var preview: ImageBitmap? by mutableStateOf(null)
        private set

    var previewKey: PreviewKey? by mutableStateOf(null)
        private set

    var failedPreview: PreviewKey? by mutableStateOf(null)
        private set

    private var closed = false

    val previews = PreviewQueue(::render)

    fun edit(change: (CapeDraft) -> CapeDraft) {
        draft = change(draft)
        lastDraft = draft
        errorKey = null
    }

    /** Opens OptiFine's cape page logged in, with the banner code, if there is one, on the clipboard. */
    fun openSite() {
        if (opening) return
        opening = true
        errorKey = null
        OptiFineEditor.openInBrowser { join ->
            opening = false
            errorKey = when (join) {
                JoinResult.JOINED -> null
                JoinResult.NOT_ONLINE -> "bettercloaks.optifine.error.offline"
                JoinResult.LOGIN_FAILED -> "bettercloaks.optifine.error.join_failed"
                JoinResult.NO_BROWSER -> "bettercloaks.optifine.error.browser"
                JoinResult.SERVICE_UNAVAILABLE -> "bettercloaks.optifine.error.join_unavailable"
            }
            if (join != JoinResult.JOINED) return@openInBrowser
            draft.codeToCopy()?.let(ClipboardHelper::setString)
            finishing = true
        }
    }

    fun keepEditing() {
        finishing = false
        errorKey = null
    }

    /** Stops previews that land after the screen closed. */
    fun close() {
        closed = true
    }

    private fun render(key: PreviewKey) {
        OptiFineEditor.submit({ fetch(key)?.let(PolyBitmap::decode) }) { bitmap ->
            if (closed) return@submit
            failedPreview = if (bitmap == null) key else null
            if (previews.finished(key, bitmap != null) && bitmap != null) {
                preview = bitmap.asComposeImageBitmap()
                previewKey = key
            }
        }
    }

    private fun fetch(key: PreviewKey): ByteArray? = when (key) {
        is PreviewKey.Preset -> OptiFineEditor.site.presetPreview(key.preset)
        is PreviewKey.Cape -> key.colours.let { OptiFineEditor.site.capePreview(it.top, it.bottom, it.text, it.shadow) }
        is PreviewKey.Banner -> OptiFineEditor.site.bannerPreview(key.code, key.top, key.bottom, key.valign.code)
    }

    private companion object {
        /** Kept for the game session, so reopening the screen brings the design back. */
        var lastDraft = CapeDraft.DEFAULT
    }
}
