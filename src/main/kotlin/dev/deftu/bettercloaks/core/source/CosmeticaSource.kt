package dev.deftu.bettercloaks.core.source

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException

object CosmeticaSource : CapeSource {
    override val id = "cosmetica"
    override val label = "Cosmetica"

    // The bulk /v2/get/info endpoint answers with an "update Cosmetica" placeholder cape for everyone.
    private const val API = "https://api.cosmetica.cc/users/"
    private const val TEXTURES = "https://cdn.cosmetica.cc/"
    private const val MILLIS_PER_TICK = 50
    private const val MAX_TICKS_PER_FRAME = 1200
    private val GSON = Gson()

    override fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch? {
        val body = http.get(API + profile.uuid.toString().replace("-", "") + "/cape") ?: return null
        return fromJson(body, http::get)
    }

    internal fun fromJson(body: ByteArray, download: (String) -> ByteArray?): CapeFetch? {
        val json = try {
            GSON.fromJson(String(body, Charsets.UTF_8), JsonElement::class.java)
        } catch (_: JsonParseException) {
            return null
        }

        val cloak = json?.takeIf { it.isJsonObject }?.asJsonObject?.get("cloak")
            ?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val texture = cloak.get("texture")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            ?: return null
        if (!texture.startsWith(TEXTURES)) return null

        val png = download(texture) ?: return null
        val ticks = int(cloak, "ticksPerFrame")
        return if (int(cloak, "frames") > 1 && ticks in 1..MAX_TICKS_PER_FRAME) {
            CapeFetch(png, frameMillis = ticks * MILLIS_PER_TICK)
        } else {
            CapeFetch(png)
        }
    }

    private fun int(json: JsonObject, name: String): Int {
        val value = json.get(name)
        if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) return 0
        val number = value.asLong
        return if (number in 0..Int.MAX_VALUE) number.toInt() else 0
    }
}
