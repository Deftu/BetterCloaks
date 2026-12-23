package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.deftu.bettercloaks.core.source.CapeImage
import dev.deftu.bettercloaks.core.source.CapeImages
import dev.deftu.bettercloaks.optifine.JoinResult
import dev.deftu.bettercloaks.optifine.OptiFineEditor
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

    val player = PlayerModel()

    /** The design the player wears, null before the first one has loaded. */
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
        val preset = (key as? PreviewKey.Preset)?.let { PresetImage.loader[it.preset] }
        if (preset != null) {
            show(key, preset.cape)
        } else {
            OptiFineEditor.submit({ fetch(key)?.let { CapeImages.decode(it) } }) { cape -> if (!closed) show(key, cape) }
        }
    }

    private fun show(key: PreviewKey, cape: CapeImage?) {
        failedPreview = if (cape == null) key else null
        if (!previews.finished(key, cape != null) || cape == null) return
        player.show(cape)
        previewKey = key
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
