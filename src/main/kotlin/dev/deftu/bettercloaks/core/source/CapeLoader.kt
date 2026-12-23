package dev.deftu.bettercloaks.core.source

import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

class CapeLoader(private val sources: List<CapeSource>, private val http: CapeHttp, private val cache: CapeDiskCache) {
    private val executor = ThreadPoolExecutor(WORKERS, WORKERS, KEEP_ALIVE_SECONDS, TimeUnit.SECONDS, LinkedBlockingQueue(QUEUE_SIZE)) { task ->
        Thread(task, "Better Cloaks cape loader").apply { isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }

    private val results = ConcurrentLinkedQueue<CapeResult>()
    private val pausedUntil = ConcurrentHashMap<String, Long>()
    private val pauseLength = ConcurrentHashMap<String, Long>()
    private val failures = ConcurrentHashMap<String, Int>()

    @Volatile
    private var lastPrune = 0L

    /** False when the source is paused or too much is queued; ask again later. */
    fun load(source: Int, profile: CapeProfile): Boolean {
        val id = sources[source].id
        if (isPaused(id)) return false
        return try {
            executor.execute { run(source, profile) }
            true
        } catch (_: RejectedExecutionException) {
            false
        }
    }

    fun poll(): CapeResult? = results.poll()

    /** Deletes one cached cape so the next load downloads it again. Blocking: call off the render thread. */
    fun forget(source: Int, uuid: UUID) {
        cache.delete(sources[source].id, uuid)
    }

    fun clearCache() {
        cache.markCleared()
        try {
            executor.execute(cache::prune)
        } catch (_: RejectedExecutionException) {
        }
    }

    private fun run(index: Int, profile: CapeProfile) {
        // Always post a result, even when something unexpected throws, or the player stays stuck loading.
        var result: CapeResult? = null
        try {
            pruneOccasionally()
            result = resolve(index, profile)
        } finally {
            results.add(result ?: CapeResult(profile.uuid, index, null, failed = true))
        }
    }

    private fun resolve(index: Int, profile: CapeProfile): CapeResult? {
        val source = sources[index]
        // The local cape changes on every edit and must never be copied into the download cache.
        val cacheable = source !== LocalSource
        val cached = if (cacheable) cache.read(source.id, profile.uuid) else null
        // Many loads can be queued by the time the first one is told to slow down.
        if (cached == null && isPaused(source.id)) return null
        val fetch = cached ?: try {
            source.fetch(profile, http).also {
                pauseLength.remove(source.id)
                failures.remove(source.id)
            }
        } catch (_: CapeThrottledException) {
            pause(source.id)
            return null
        } catch (_: IOException) {
            if (cacheable && failures.merge(source.id, 1, Int::plus).let { it != null && it >= MAX_FAILURES }) pause(source.id)
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }

        val image = fetch?.let { CapeImages.decode(it.png, it.cropped, it.maxPixels) }
        // Something else, such as a network's sign-in page, can answer in the service's place.
        if (fetch != null && image != null && cached == null && cacheable) cache.write(source.id, profile.uuid, fetch)
        return CapeResult(
            profile.uuid,
            index,
            image,
            failed = false,
            glint = fetch?.glint == true,
            upsideDown = fetch?.upsideDown == true,
            frameMillis = fetch?.frameMillis ?: CapeFetch.DEFAULT_FRAME_MILLIS,
        )
    }

    private fun isPaused(id: String) = System.currentTimeMillis() < (pausedUntil[id] ?: 0L)

    @Synchronized
    private fun pause(id: String) {
        if (isPaused(id)) return
        failures.remove(id)
        val length = ((pauseLength[id] ?: (MIN_PAUSE_MILLIS / 2)) * 2).coerceAtMost(MAX_PAUSE_MILLIS)
        pauseLength[id] = length
        pausedUntil[id] = System.currentTimeMillis() + length
    }

    private fun pruneOccasionally() {
        val now = System.currentTimeMillis()
        if (now - lastPrune < PRUNE_INTERVAL_MILLIS) return
        lastPrune = now
        cache.prune()
    }

    private companion object {
        const val WORKERS = 4
        const val QUEUE_SIZE = 1024
        const val MAX_FAILURES = 3
        const val KEEP_ALIVE_SECONDS = 30L
        const val MIN_PAUSE_MILLIS = 30_000L
        const val MAX_PAUSE_MILLIS = 600_000L
        const val PRUNE_INTERVAL_MILLIS = 600_000L
    }
}
