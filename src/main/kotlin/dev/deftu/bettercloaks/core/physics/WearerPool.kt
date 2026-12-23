package dev.deftu.bettercloaks.core.physics

class WearerPool<K : Any, V : Wearer>(capacity: Int = 128, private val create: () -> V) {
    private val entries = object : LinkedHashMap<K, V>(INITIAL_CAPACITY, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?) = size > capacity
    }

    fun get(key: K): V = entries.getOrPut(key, create)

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
