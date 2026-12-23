package dev.deftu.bettercloaks.core.source

import dev.deftu.bettercloaks.core.local.LocalCapeStore
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.metadata.CustomValue
import java.util.UUID

/** Your own cape from the local store. Never cached on disk and never shown on anyone else. */
object LocalSource : CapeSource {
    override val id = "local"
    override val label = "Local"

    /** Set to false under "custom" in any mod's fabric.mod.json, this turns local capes off for as long as that mod is installed. */
    private const val SWITCH = "bettercloaks:local_capes"

    val enabled = FabricLoader.getInstance().allMods.none { mod ->
        mod.metadata.getCustomValue(SWITCH)?.takeIf { it.type == CustomValue.CvType.BOOLEAN }?.asBoolean == false
    }

    val store: LocalCapeStore by lazy { LocalCapeStore(FabricLoader.getInstance().configDir.resolve("bettercloaks").resolve("local")) }

    /** The local player's UUID, kept current by the client thread. */
    @Volatile
    var player: UUID? = null

    override fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch? {
        if (profile.uuid != player) return null
        return store.read()
    }
}
