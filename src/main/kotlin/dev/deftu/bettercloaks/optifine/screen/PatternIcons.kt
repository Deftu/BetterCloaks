package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import dev.deftu.bettercloaks.core.banner.BannerPattern
import dev.deftu.bettercloaks.core.banner.BannerVAlign
import dev.deftu.bettercloaks.optifine.OptiFineEditor
import net.fabricmc.loader.api.FabricLoader
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.ArrayDeque
import java.util.EnumSet
import java.util.Locale
import javax.imageio.ImageIO

/**
 * Pattern picker icons: OptiFine's render of one black layer on a white banner, cropped to the
 * cape's front. Kept on disk, apart from the cape cache and its expiry, so each pattern is fetched once.
 *
 * Fetches run one at a time, so a preview asked for meanwhile waits behind at most one icon.
 * Client thread only.
 */
object PatternIcons {
    private const val BASE = "pa"
    private const val LAYER_COLOUR = 'a'
    private const val FILL = "FFFFFF"
    private const val CAPE_AREA_WIDTH = 46
    private const val FRONT_WIDTH = 10
    private const val FRONT_HEIGHT = 16

    private val dir: Path by lazy {
        FabricLoader.getInstance().gameDir.resolve("bettercloaks").resolve("optifine-patterns")
    }

    private val icons = mutableStateMapOf<BannerPattern, ImageBitmap>()
    private val asked = EnumSet.noneOf(BannerPattern::class.java)
    private val queue = ArrayDeque<BannerPattern>()
    private var busy = false

    /** The icon, or null until [request] has loaded it. Reading it in composition recomposes once it arrives. */
    fun icon(pattern: BannerPattern): ImageBitmap? = icons[pattern]

    /** Loads the icon from disk, or from OptiFine, unless it was asked for already. */
    fun request(pattern: BannerPattern) {
        if (pattern == BannerPattern.EMPTY || pattern in icons || !asked.add(pattern)) return
        queue.add(pattern)
        pump()
    }

    /** Lets patterns that failed to load be asked for again, e.g. when the editor is reopened. */
    fun retryFailed() {
        asked.retainAll(icons.keys)
        asked.addAll(queue)
    }

    private fun pump() {
        if (busy) return
        val pattern = queue.poll() ?: return
        busy = true
        OptiFineEditor.submit({ load(pattern) }) { bitmap ->
            busy = false
            if (bitmap != null) icons[pattern] = bitmap.asComposeImageBitmap()
            pump()
        }
    }

    private fun load(pattern: BannerPattern): PolyBitmap? {
        val file = dir.resolve(pattern.name.lowercase(Locale.ROOT) + ".png")
        val cached = try {
            if (Files.isRegularFile(file)) Files.readAllBytes(file) else null
        } catch (_: IOException) {
            null
        }
        cached?.let(::crop)?.let { return it }

        val code = BASE + LAYER_COLOUR + pattern.code
        val png = OptiFineEditor.site.bannerPreview(code, FILL, FILL, BannerVAlign.SCALE.code) ?: return null
        val icon = crop(png) ?: return null
        write(file, png)
        return icon
    }

    private fun crop(png: ByteArray): PolyBitmap? {
        val image = try {
            ImageIO.read(ByteArrayInputStream(png))
        } catch (_: IOException) {
            null
        } ?: return null
        val scale = image.width / CAPE_AREA_WIDTH
        if (scale < 1 || image.height < (FRONT_HEIGHT + 1) * scale) return null
        return PolyBitmap.fromAwt(image.getSubimage(scale, scale, FRONT_WIDTH * scale, FRONT_HEIGHT * scale))
    }

    private fun write(file: Path, png: ByteArray) {
        try {
            Files.createDirectories(file.parent)
            val temp = Files.createTempFile(file.parent, file.fileName.toString(), ".tmp")
            Files.write(temp, png)
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: IOException) {
            // Without the file the icon is fetched again next time.
        }
    }
}
