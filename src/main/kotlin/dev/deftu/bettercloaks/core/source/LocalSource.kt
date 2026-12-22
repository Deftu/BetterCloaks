package dev.deftu.bettercloaks.core.source

import dev.deftu.bettercloaks.core.local.LocalCapeStore
import net.fabricmc.loader.api.FabricLoader
import java.util.UUID

/** Your own cape from the local store. Never cached on disk and never shown on anyone else. */
object LocalSource : CapeSource {
    override val id = "local"
    override val label = "Local"

    val store: LocalCapeStore by lazy { LocalCapeStore(FabricLoader.getInstance().configDir.resolve("bettercloaks").resolve("local")) }

    /** The local player's UUID, kept current by the client thread. */
    @Volatile
    var player: UUID? = null

    override fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch? {
        if (profile.uuid != player) return null
        return store.read()
    }
}
