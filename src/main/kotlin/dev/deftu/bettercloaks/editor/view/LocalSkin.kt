package dev.deftu.bettercloaks.editor.view

import dev.deftu.bettercloaks.source.TextureId
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import javax.imageio.ImageIO
//? if >=1.21.11 {
import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.core.ClientAsset
import net.minecraft.world.entity.player.PlayerModelType
//?} else if >=1.21 {
/*import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.client.resources.PlayerSkin
*///?} else {
/*import com.mojang.authlib.GameProfile
import com.mojang.authlib.minecraft.MinecraftProfileTexture
import net.minecraft.client.resource.skin.DefaultSkinUtils
*///?}

/**
 * Reads the signed-in player's skin for the editor's 3D view. The GPU copy can't be read back on
 * every version, so this reads the file vanilla's skin manager cached under the assets folder, or
 * the default skin from the resource packs. Blocks: call it off the render thread.
 */
object LocalSkin {
    private const val WAIT_SECONDS = 10L
    private const val POLL_MILLIS = 100L
    //? if <1.21 {
    /*private const val SLIM = "slim"
    *///?}

    /** Never fails: without any skin to read, it completes with a blank one. */
    fun loadAsync(): CompletableFuture<SkinPixels> = CompletableFuture.supplyAsync(::load).exceptionally { SkinPixels.blank() }

    private fun load(): SkinPixels {
        val mc = Minecraft.getInstance()
        val own = try {
            own(mc)
        } catch (_: IOException) {
            null
        } catch (_: ExecutionException) {
            null
        } catch (_: TimeoutException) {
            null
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        }

        return own ?: fallback(mc) ?: SkinPixels.blank()
    }

    private fun own(mc: Minecraft): SkinPixels? {
        //? if >=1.21.11 {
        val skin = mc.skinManager.get(mc.gameProfile).get(WAIT_SECONDS, TimeUnit.SECONDS).orElse(null) ?: return null
        val slim = skin.model() == PlayerModelType.SLIM
        val body = skin.body()
        val url = (body as? ClientAsset.DownloadedTexture)?.url()
        val resource = body.texturePath()
        //?} else if >=1.21 {
        /*val skin = mc.skinManager.getOrLoad(mc.gameProfile).get(WAIT_SECONDS, TimeUnit.SECONDS)
        val slim = skin.model() == PlayerSkin.Model.SLIM
        val url = skin.textureUrl()
        val resource = skin.texture()
        *///?} else {
        /*val session = mc.session.profile
        val profile = GameProfile(session.id, session.name)
        profile.properties.putAll(mc.profileProperties)
        val texture = mc.sessionService.getTextures(profile, false)[MinecraftProfileTexture.Type.SKIN] ?: return null
        val slim = texture.getMetadata("model") == SLIM
        val url: String? = texture.url
        val resource: TextureId? = null
        mc.submit(Runnable { mc.skinManager.register(texture, MinecraftProfileTexture.Type.SKIN) })
        *///?}

        if (url == null) return resource?.let { resourceSkin(mc, it, slim) }
        //? if >=1.21 {
        val file = SkinFiles.cacheFile(skinsDirectory(mc), url, true)
        //?} else {
        /*val file = SkinFiles.cacheFile(skinsDirectory(mc), url, false)
        *///?}
        return waitFor(file)?.let { Files.newInputStream(it).use { stream -> decode(stream, slim) } }
    }

    private fun fallback(mc: Minecraft): SkinPixels? {
        //? if >=1.21.11 {
        val skin = DefaultPlayerSkin.get(profileId(mc))
        return resourceSkin(mc, skin.body().texturePath(), skin.model() == PlayerModelType.SLIM)
        //?} else if >=1.21 {
        /*val skin = DefaultPlayerSkin.get(profileId(mc))
        return resourceSkin(mc, skin.texture(), skin.model() == PlayerSkin.Model.SLIM)
        *///?} else {
        /*val id = profileId(mc)
        return resourceSkin(mc, DefaultSkinUtils.getDefaultSkin(id), DefaultSkinUtils.getDefaultModelType(id) == SLIM)
        *///?}
    }

    private fun profileId(mc: Minecraft): UUID =
        //? if >=1.21 {
        mc.user.profileId
        //?} else {
        /*mc.session.profile.id ?: UUID(0L, 0L)
        *///?}

    private fun resourceSkin(mc: Minecraft, id: TextureId, slim: Boolean): SkinPixels? = try {
        //? if >=1.21 {
        mc.resourceManager.getResource(id).orElse(null)?.open()?.use { decode(it, slim) }
        //?} else {
        /*mc.resourceManager.getResource(id).asStream().use { decode(it, slim) }
        *///?}
    } catch (_: IOException) {
        null
    }

    // Vanilla writes the file before the skin future completes, but 1.8.9 only starts the download when asked.
    private fun waitFor(file: Path): Path? {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS)
        while (!Files.isRegularFile(file)) {
            if (System.nanoTime() > deadline) return null
            Thread.sleep(POLL_MILLIS)
        }

        return file
    }

    private fun decode(stream: InputStream, slim: Boolean): SkinPixels? {
        val image = ImageIO.read(stream) ?: return null
        val w = image.width
        val h = image.height
        if (w != SkinPixels.SIZE || h > SkinPixels.SIZE) return null
        return SkinPixels.fromImage(w, h, image.getRGB(0, 0, w, h, null, 0, w), slim)
    }

    // The launcher passes --assetsDir; a dev or odd launch without it keeps assets in the game folder.
    private fun skinsDirectory(mc: Minecraft): Path {
        val args = FabricLoader.getInstance().getLaunchArguments(true)
        for (i in 0 until args.size - 1) {
            if (args[i] == "--assetsDir") return Path.of(args[i + 1]).resolve("skins")
        }

        return mc.gameDirectory.toPath().resolve("assets").resolve("skins")
    }
}
