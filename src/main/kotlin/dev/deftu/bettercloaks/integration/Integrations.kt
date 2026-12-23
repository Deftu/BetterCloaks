package dev.deftu.bettercloaks.integration

import dev.deftu.bettercloaks.BetterCloaks
import dev.deftu.bettercloaks.api.BetterCloaksIntegration
import net.fabricmc.loader.api.FabricLoader
import org.apache.logging.log4j.LogManager

object Integrations {
    private const val ENTRYPOINT = "${BetterCloaks.ID}:integration"

    /** A mod whose integration breaks loses only that. */
    fun load() {
        for (container in FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, BetterCloaksIntegration::class.java)) {
            runCatching { container.entrypoint.onReady(CloaksApi) }.onFailure {
                LogManager.getLogger(BetterCloaks.NAME).error("The Better Cloaks integration of {} failed", container.provider.metadata.id, it)
            }
        }
    }
}
