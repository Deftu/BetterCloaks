package dev.deftu.bettercloaks.core.source

object OptiFineSource : CapeSource {
    override val id = "optifine"
    override val label = "OptiFine"

    private val NAME = Regex("[A-Za-z0-9_]{1,16}")

    override fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch? {
        if (!NAME.matches(profile.name)) return null
        // s.optifine.net serves capes over plain HTTP only; HTTPS doesn't connect.
        return http.get("http://s.optifine.net/capes/${profile.name}.png")?.let(::CapeFetch)
    }
}
