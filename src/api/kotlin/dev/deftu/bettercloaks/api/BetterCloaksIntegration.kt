package dev.deftu.bettercloaks.api

/**
 * Where other mods hook into Better Cloaks. List your implementation under the `bettercloaks:integration` entrypoint of
 * your `fabric.mod.json`, and keep every use of this API inside it. Only Better Cloaks loads that class, so your mod
 * still works without it.
 */
public interface BetterCloaksIntegration {
    /** Runs once while Better Cloaks starts, which can be before your own mod has. Keep [api] to use it later. */
    public fun onReady(api: BetterCloaksApi)
}
