package dev.deftu.bettercloaks.source

/** Holds the skin built from the last original, so the hot path only allocates when the original changes. */
class CapeSkinCache(private val cape: TextureId?, private val elytra: Boolean) {
    private var base: Any? = UNSET
    private var value: Any? = null

    fun get(original: CapeSkin): CapeSkin {
        if (base !== original) {
            base = original
            value = CapeSkins.withCape(original, cape, elytra)
        }

        return value as CapeSkin
    }

    private companion object {
        val UNSET = Any()
    }
}
