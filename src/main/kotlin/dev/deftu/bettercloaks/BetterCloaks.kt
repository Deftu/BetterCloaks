package dev.deftu.bettercloaks

import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.integration.Integrations
import dev.deftu.bettercloaks.optifine.OptiFineEditor
import dev.deftu.bettercloaks.source.SourcedCapes
import net.fabricmc.api.ClientModInitializer

object BetterCloaks : ClientModInitializer {
    const val NAME = "Better Cloaks"
    const val ID = "bettercloaks"
    const val ICON = "/assets/bettercloaks/bettercloaks.svg"

    override fun onInitializeClient() {
        BetterCloaksConfig.preload()
        SourcedCapes.initialize()
        OptiFineEditor.initialize()
        Integrations.load()
    }
}
