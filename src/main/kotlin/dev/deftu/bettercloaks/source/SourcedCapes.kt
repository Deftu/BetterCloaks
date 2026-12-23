package dev.deftu.bettercloaks.source

import dev.deftu.bettercloaks.BetterCloaks
import dev.deftu.bettercloaks.api.CapeAnswer
import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.config.EffectMode
import dev.deftu.bettercloaks.core.source.CapeDiskCache
import dev.deftu.bettercloaks.core.source.CapeHttp
import dev.deftu.bettercloaks.core.source.CapeLoader
import dev.deftu.bettercloaks.core.source.CapeProfile
import dev.deftu.bettercloaks.core.source.CapeResult
import dev.deftu.bettercloaks.core.source.CapeSources
import dev.deftu.bettercloaks.core.source.LocalSource
import dev.deftu.bettercloaks.optifine.GameAccount
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.player.AbstractClientPlayer
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.function.Consumer

object SourcedCapes {
    private const val MAX_PLAYERS = 256

    // Four 512-wide frames.
    private const val UPLOAD_PIXELS_PER_TICK = 1 shl 19
    private const val SWEEP_TICKS = 100L
    private const val IDLE_TICKS = 2_400L
    private const val MISSING_TICKS = 12_000L
    private const val RETRY_TICKS = 600L
    private const val ACCOUNT_UUID_VERSION = 4

    // What Hypixel and Citizens give their NPCs. Nicked and offline-mode players have other versions.
    private const val NPC_UUID_VERSION = 2
    private const val CACHE_MINUTES = 30L

    private val loader = CapeLoader(
        CapeSources.ALL,
        CapeHttp("BetterCloaks/" + FabricLoader.getInstance().getModContainer(BetterCloaks.ID).map { it.metadata.version.friendlyString }.orElse("dev")),
        CapeDiskCache(FabricLoader.getInstance().gameDir.resolve(BetterCloaks.ID).resolve("cache"), TimeUnit.MINUTES.toMillis(CACHE_MINUTES)),
    )

    private val players = HashMap<UUID, PlayerCapes>()
    private var ticks = 0L
    private var localRevision = 0
    private var upload: CapeUpload? = null
    private var uploads = 0

    @Volatile
    private var clientThread: Thread? = null

    fun initialize() {
        EventManager.register(TickEvent.End::class.java, Consumer { tick() })
    }

    @JvmStatic
    fun apply(player: AbstractClientPlayer, original: CapeSkin): CapeSkin {
        if (!ready()) return original
        val capes = players[player.uuid] ?: track(player.uuid, nameOf(player)) ?: return original
        val mojang = CapeSkins.hasCape(original)
        val cape = choose(capes, mojang)
        return when {
            cape != null -> cape.skin(original)
            mojang && hidesMojang() -> capes.hidden(original)
            else -> original
        }
    }

    /** What [apply] would show for a player who may not be in the world. */
    fun answer(uuid: UUID, name: String, mojang: Boolean): CapeAnswer {
        if (!ready()) return CapeAnswer.None
        val capes = players[uuid] ?: track(uuid, name) ?: return CapeAnswer.None
        return choose(capes, mojang)?.answer() ?: if (hidesMojang()) CapeAnswer.Hidden else CapeAnswer.None
    }

    private fun ready(): Boolean {
        val settings = BetterCloaksConfig.settings
        return settings.enabled && settings.sources !== CapeSources.VANILLA_ONLY && Thread.currentThread() === clientThread
    }

    private fun hidesMojang(): Boolean = CapeSources.MOJANG !in BetterCloaksConfig.settings.sources

    /** Null when Mojang's cape comes first, or there is none yet. */
    private fun choose(capes: PlayerCapes, mojang: Boolean): SourcedCape? {
        capes.lastSeen = ticks
        capes.shown = null
        for (source in BetterCloaksConfig.settings.sources) {
            if (source == CapeSources.MOJANG) {
                if (mojang) return null
                continue
            }

            val cape = capes.capes[source]
            if (cape != null) {
                // A failed refetch leaves the old cape up.
                if (capes.status[source] == PlayerCapes.FAILED) request(capes, source)
                capes.shown = cape
                return cape
            }

            request(capes, source)
        }

        return null
    }

    /** Whether to draw enchantment glint on this wearer's [cape]. Render thread only. */
    fun glint(uuid: UUID, cape: TextureId?): Boolean {
        val settings = BetterCloaksConfig.settings
        if (!settings.enabled) return false
        return when (if (isYou(uuid)) settings.glintYou else settings.glintOthers) {
            EffectMode.OFF -> false
            EffectMode.ALWAYS -> true
            EffectMode.SOURCE -> worn(uuid, cape)?.glint == true
        }
    }

    /** Whether this wearer's [cape] has see-through pixels, which vanilla's solid cape draws black. Render thread only. */
    fun translucent(uuid: UUID, cape: TextureId?): Boolean = worn(uuid, cape)?.translucent == true

    /** Whether to draw this player upside down. NPCs never are, unless the server names them so. Render thread only. */
    @JvmStatic
    fun upsideDown(uuid: UUID): Boolean {
        val settings = BetterCloaksConfig.settings
        if (!settings.enabled) return false
        return when (if (isYou(uuid)) settings.upsideDownYou else settings.upsideDownOthers) {
            EffectMode.OFF -> false
            EffectMode.ALWAYS -> isYou(uuid) || uuid.version() != NPC_UUID_VERSION
            EffectMode.SOURCE -> shown(uuid)?.upsideDown == true
        }
    }

    private fun isYou(uuid: UUID): Boolean = uuid == LocalSource.player

    // Another mod can put its own cape over the one shown here.
    private fun worn(uuid: UUID, cape: TextureId?): SourcedCape? = if (cape == null) null else shown(uuid)?.takeIf { it.owns(cape) }

    private fun shown(uuid: UUID): SourcedCape? {
        if (BetterCloaksConfig.settings.sources === CapeSources.VANILLA_ONLY) return null
        return players[uuid]?.shown
    }

    /** Deletes the downloaded copy of one player's cape. Blocking: call off the render thread. */
    fun forgetDownload(uuid: UUID, source: Int) {
        loader.forget(source, uuid)
    }

    /** Downloads one player's cape again, keeping the old one on screen until the new one arrives. Client thread only. */
    fun refetch(uuid: UUID, source: Int) {
        val capes = players[uuid] ?: return
        capes.status[source] = PlayerCapes.UNKNOWN
        request(capes, source)
    }

    fun clear() {
        for (capes in players.values) capes.release()
        players.clear()
        loader.clearCache()
    }

    private fun track(uuid: UUID, name: String): PlayerCapes? {
        // Servers give NPCs non-account UUIDs. Asking cape services about them only wastes requests.
        if (uuid.version() != ACCOUNT_UUID_VERSION && !isYou(uuid)) return null
        return PlayerCapes(CapeProfile(uuid, name), CapeSources.ALL.size).also { players[uuid] = it }
    }

    private fun nameOf(player: AbstractClientPlayer): String =
        //? if >=1.21.11 {
        player.gameProfile.name()
        //?} else {
        /*player.gameProfile.name
        *///?}

    private fun request(capes: PlayerCapes, source: Int) {
        val status = capes.status[source]
        if (status == PlayerCapes.LOADING) return
        if ((status == PlayerCapes.MISSING || status == PlayerCapes.FAILED) && ticks < capes.retryAt[source]) return

        if (source == CapeSources.LOCAL && capes.profile.uuid != LocalSource.player) {
            capes.status[source] = PlayerCapes.MISSING
            capes.retryAt[source] = ticks + MISSING_TICKS
            return
        }

        if (loader.load(source, capes.profile)) {
            capes.status[source] = PlayerCapes.LOADING
        } else {
            capes.status[source] = PlayerCapes.FAILED
            capes.retryAt[source] = ticks + RETRY_TICKS
        }
    }

    private fun tick() {
        clientThread = Thread.currentThread()
        ticks++

        upload()
        followPlayer()
        refreshLocal()
        if (ticks % SWEEP_TICKS == 0L) sweep()
    }

    private fun upload() {
        var budget = UPLOAD_PIXELS_PER_TICK
        while (budget > 0) {
            val current = upload ?: nextUpload() ?: return
            upload = current
            if (players[current.capes.profile.uuid] !== current.capes) {
                current.release()
                upload = null
                continue
            }

            budget -= current.step()
            if (!current.done) continue
            upload = null
            val capes = current.capes
            capes.capes[current.source]?.release()
            capes.capes[current.source] = current.finish()
            capes.status[current.source] = PlayerCapes.READY
        }
    }

    private fun nextUpload(): CapeUpload? {
        while (true) {
            val result = loader.poll() ?: return null
            val capes = players[result.uuid] ?: continue
            return receive(capes, result) ?: continue
        }
    }

    // Another account, or a server that hands out its own UUIDs. Without a world, only the account is left to go by.
    private fun followPlayer() {
        val uuid = Minecraft.getInstance().player?.uuid ?: GameAccount.current()?.uuid ?: return
        val last = LocalSource.player
        if (uuid == last) return
        LocalSource.player = uuid
        players[uuid]?.let { it.status[CapeSources.LOCAL] = PlayerCapes.UNKNOWN }
        val old = players[last] ?: return
        old.shown = null
        old.capes[CapeSources.LOCAL]?.release()
        old.capes[CapeSources.LOCAL] = null
        old.status[CapeSources.LOCAL] = PlayerCapes.UNKNOWN
    }

    private fun refreshLocal() {
        val revision = LocalSource.store.revision
        if (revision == localRevision) return
        val capes = LocalSource.player?.let { players[it] }
        if (capes != null) {
            // A load already running may have read the old file, so wait for it and ask again.
            if (capes.status[CapeSources.LOCAL] == PlayerCapes.LOADING) return
            capes.status[CapeSources.LOCAL] = PlayerCapes.UNKNOWN
            request(capes, CapeSources.LOCAL)
            if (capes.status[CapeSources.LOCAL] != PlayerCapes.LOADING) return
        }

        localRevision = revision
    }

    private fun receive(capes: PlayerCapes, result: CapeResult): CapeUpload? {
        val source = result.source
        val image = result.image
        when {
            result.failed -> {
                capes.status[source] = PlayerCapes.FAILED
                capes.retryAt[source] = ticks + RETRY_TICKS
            }
            image == null -> {
                capes.capes[source]?.release()
                capes.capes[source] = null
                capes.status[source] = PlayerCapes.MISSING
                capes.retryAt[source] = ticks + MISSING_TICKS
            }
            else -> return CapeUpload(capes, result, image, "capes/${CapeSources.ALL[source].id}/${result.uuid}/${uploads++}")
        }

        return null
    }

    private fun sweep() {
        val iterator = players.values.iterator()
        while (iterator.hasNext()) {
            val capes = iterator.next()
            if (ticks - capes.lastSeen > IDLE_TICKS) {
                capes.release()
                iterator.remove()
            }
        }

        if (players.size > MAX_PLAYERS) {
            for (capes in players.values.sortedBy { it.lastSeen }.take(players.size - MAX_PLAYERS)) {
                capes.release()
                players.remove(capes.profile.uuid)
            }
        }
    }
}
