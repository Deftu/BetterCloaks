package dev.deftu.bettercloaks.core.source

interface CapeSource {
    val id: String
    val label: String

    /**
     * Runs on a worker thread. Returns null when the player has no cape there.
     * Throws [CapeThrottledException] when the service asks us to slow down.
     */
    fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch?
}
