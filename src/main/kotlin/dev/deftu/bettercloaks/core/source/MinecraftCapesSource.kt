package dev.deftu.bettercloaks.core.source

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParseException

object MinecraftCapesSource : CapeSource {
    override val id = "minecraftcapes"
    override val label = "MinecraftCapes"

    private const val API = "https://api.minecraftcapes.net/"
    private const val TEXTURES = "https://textures.minecraftcapes.net/"
    private val GSON = Gson()

    override fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch? {
        val body = http.get(API + "profile/" + profile.uuid.toString().replace("-", "")) ?: return null
        val json = try {
            GSON.fromJson(String(body, Charsets.UTF_8), JsonObject::class.java)
        } catch (_: JsonParseException) {
            return null
        } ?: return null

        val url = json.get("cape_url")?.takeIf { it.isJsonPrimitive }?.asString ?: return null
        if (!url.startsWith(TEXTURES)) return null
        return http.get(url)?.let(::CapeFetch)
    }
}
