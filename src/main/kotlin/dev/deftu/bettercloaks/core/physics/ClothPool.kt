package dev.deftu.bettercloaks.core.physics

class ClothPool<K : Any>(capacity: Int = 128) {
    private val entries = object : LinkedHashMap<K, WearerCloth>(INITIAL_CAPACITY, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, WearerCloth>?) = size > capacity
    }

    fun get(key: K): WearerCloth = entries.getOrPut(key, ::WearerCloth)

    // Allocates an iterator; call it rarely.
    fun sweep(cutoffNanos: Long) {
        val it = entries.values.iterator()
        while (it.hasNext()) {
            if (it.next().lastSeenNanos < cutoffNanos) it.remove()
        }
    }

    private companion object {
        const val INITIAL_CAPACITY = 32
        const val LOAD_FACTOR = 0.75f
    }
}
