package dev.deftu.bettercloaks.config

import dev.deftu.bettercloaks.core.elytra.WingStyle
import dev.deftu.bettercloaks.core.physics.CapeStyle

class CapeSettings(
    val enabled: Boolean,
    val style: CapeStyle,
    val wings: WingStyle,
    val windStrength: Float,
    val fullDetailDistance: Float,
    val motionDistance: Float,
    val sources: IntArray,
    val glintYou: EffectMode,
    val glintOthers: EffectMode,
    val upsideDownYou: EffectMode,
    val upsideDownOthers: EffectMode,
)
