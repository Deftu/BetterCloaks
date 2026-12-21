package dev.deftu.bettercloaks.config

import dev.deftu.bettercloaks.BetterCloaks
import org.polyfrost.oneconfig.api.config.v1.KtConfig

object BetterCloaksConfig : KtConfig("bettercloaks.json", BetterCloaks.NAME, Category.VISUALS, BetterCloaks.ICON) {
    var enabled by masterToggle()
}
