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
        val png = http.get(url) ?: return null
        return CapeFetch(png, glint = flag(json, "capeGlint"), upsideDown = flag(json, "upsideDown"))
    }

    private fun flag(json: JsonObject, name: String): Boolean {
        val value = json.get(name)
        return value != null && value.isJsonPrimitive && value.asJsonPrimitive.isBoolean && value.asBoolean
    }
}
